package semva.adquisicion;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import semva.modelo.Lectura;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Prueba de punta a punta de la recepcion: se envia por HTTP el mismo JSON que
 * manda el ESP32 y se comprueba que el destino (procesamiento) recibe las lecturas.
 */
class ServidorAdquisicionTest {

    final List<Lectura> recibidas = new CopyOnWriteArrayList<>();
    final HttpClient cliente = HttpClient.newHttpClient();
    ServidorAdquisicion servidor;

    @BeforeEach
    void iniciar() throws Exception {
        servidor = new ServidorAdquisicion(0, recibidas::add, () -> LocalDateTime.of(2026, 12, 14, 12, 0));
        servidor.setMostrarEnConsola(false);
        servidor.iniciar();
    }

    @AfterEach
    void detener() {
        servidor.detener();
    }

    HttpResponse<String> post(String cuerpo) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create("http://localhost:" + servidor.puerto() + "/lecturas"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(cuerpo)).build();
        return cliente.send(req, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void entregaAlDestinoLasLecturasQueEnviaElNodo() throws Exception {
        String json = "[{\"id_nodo\":1,\"id_variable\":1,\"valor\":27.4,\"fecha_hora\":\"2026-12-14 08:00:00\"},"
                + "{\"id_nodo\":1,\"id_variable\":2,\"valor\":64.8,\"fecha_hora\":\"2026-12-14 08:00:00\"},"
                + "{\"id_nodo\":1,\"id_variable\":3,\"valor\":1520,\"fecha_hora\":\"2026-12-14 08:00:00\"}]";
        HttpResponse<String> r = post(json);

        assertEquals(200, r.statusCode());
        assertEquals("{\"recibidas\":3}", r.body());
        assertEquals(3, recibidas.size());
        assertEquals(Lectura.nueva(1, 1, new BigDecimal("27.4"), LocalDateTime.of(2026, 12, 14, 8, 0)), recibidas.get(0));
        assertEquals(3, servidor.lecturasRecibidas());
    }

    @Test
    void sinFechaUsaLaHoraDelServidor() throws Exception {
        assertEquals(200, post("{\"id_nodo\":3,\"id_variable\":1,\"valor\":22.1}").statusCode());
        assertEquals(LocalDateTime.of(2026, 12, 14, 12, 0), recibidas.get(0).fechaHora());
    }

    @Test
    void rechazaMensajesMalFormadosSinEntregarNada() throws Exception {
        HttpResponse<String> r = post("[{\"id_nodo\":1,\"id_variable\":1,\"valor\":27.4},{\"id_nodo\":1}]");
        assertEquals(400, r.statusCode());
        assertTrue(r.body().contains("error"));
        assertTrue(recibidas.isEmpty(), "si una lectura del mensaje esta mal, no se entrega ninguna");
        assertEquals(1, servidor.mensajesRechazados());
    }

    @Test
    void soloAceptaPost() throws Exception {
        HttpRequest get = HttpRequest.newBuilder(URI.create("http://localhost:" + servidor.puerto() + "/lecturas")).GET().build();
        assertEquals(405, cliente.send(get, HttpResponse.BodyHandlers.ofString()).statusCode());
    }

    @Test
    void siElDestinoFallaRespondeError500() throws Exception {
        servidor.detener();
        servidor = new ServidorAdquisicion(0, l -> { throw new IllegalStateException("base no disponible"); });
        servidor.setMostrarEnConsola(false);
        servidor.iniciar();
        HttpResponse<String> r = post("{\"id_nodo\":1,\"id_variable\":1,\"valor\":20}");
        assertEquals(500, r.statusCode());
        assertTrue(r.body().contains("base no disponible"));
    }

    @Test
    void recibeLecturasSimuladasDeVariosNodos() throws Exception {
        SimuladorSensores sim = new SimuladorSensores(5, 0, new Random(9));
        LocalDateTime t = LocalDateTime.of(2026, 12, 14, 8, 0);
        for (int i = 0; i < 10; i++) {
            assertEquals(200, post(LecturaJson.escribir(sim.generar(t.plusSeconds(i * 3L)))).statusCode());
        }
        assertEquals(150, recibidas.size());
        HttpRequest estado = HttpRequest.newBuilder(URI.create("http://localhost:" + servidor.puerto() + "/estado")).GET().build();
        assertEquals("{\"lecturas\":150,\"mensajes\":10,\"rechazados\":0}",
                cliente.send(estado, HttpResponse.BodyHandlers.ofString()).body());
    }
}
