package semva.adquisicion;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import semva.modelo.Lectura;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

/**
 * Recepcion de lecturas en el backend. El ESP32 envia por Wi-Fi un POST HTTP a
 * /lecturas con las lecturas en JSON (ver {@link LecturaJson}); el servidor las
 * convierte al formato comun y las entrega al {@link DestinoLecturas}, que es el
 * modulo de procesamiento.
 *
 * Respuestas:
 *   200 {"recibidas": n}         todo bien
 *   400 {"error": "..."}         mensaje mal formado (no se entrega nada)
 *   405                          metodo distinto de POST
 *   500 {"error": "..."}         el destino fallo (por ejemplo, la base de datos)
 * GET /estado devuelve cuantas lecturas y mensajes se han recibido.
 *
 * Usa el servidor HTTP que ya trae Java, sin dependencias externas.
 */
public class ServidorAdquisicion {

    private static final int TAMANO_MAXIMO = 64 * 1024;

    private final HttpServer servidor;
    private final DestinoLecturas destino;
    private final Supplier<LocalDateTime> reloj;
    private final AtomicLong lecturasRecibidas = new AtomicLong();
    private final AtomicLong mensajesRecibidos = new AtomicLong();
    private final AtomicLong mensajesRechazados = new AtomicLong();
    private volatile boolean mostrarEnConsola = true;

    public ServidorAdquisicion(int puerto, DestinoLecturas destino) throws IOException {
        this(puerto, destino, LocalDateTime::now);
    }

    public ServidorAdquisicion(int puerto, DestinoLecturas destino, Supplier<LocalDateTime> reloj) throws IOException {
        this.destino = destino;
        this.reloj = reloj;
        this.servidor = HttpServer.create(new InetSocketAddress(puerto), 0);
        this.servidor.createContext("/lecturas", this::atenderLecturas);
        this.servidor.createContext("/estado", this::atenderEstado);
        this.servidor.setExecutor(Executors.newFixedThreadPool(4));
    }

    public void iniciar() {
        servidor.start();
    }

    public void detener() {
        servidor.stop(0);
        ((java.util.concurrent.ExecutorService) servidor.getExecutor()).shutdownNow();
    }

    /** Puerto real (util cuando se crea con puerto 0 en las pruebas). */
    public int puerto() {
        return servidor.getAddress().getPort();
    }

    public void setMostrarEnConsola(boolean mostrar) {
        this.mostrarEnConsola = mostrar;
    }

    public long lecturasRecibidas() { return lecturasRecibidas.get(); }
    public long mensajesRecibidos() { return mensajesRecibidos.get(); }
    public long mensajesRechazados() { return mensajesRechazados.get(); }

    private void atenderLecturas(HttpExchange ex) throws IOException {
        try (ex) {
            if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
                ex.getResponseHeaders().add("Allow", "POST");
                responder(ex, 405, "{\"error\":\"Use POST\"}");
                return;
            }
            String cuerpo;
            try {
                cuerpo = leerCuerpo(ex.getRequestBody());
            } catch (FormatoLecturaException e) {
                rechazar(ex, e.getMessage());
                return;
            }
            List<Lectura> lecturas;
            try {
                lecturas = LecturaJson.leer(cuerpo, reloj);
            } catch (FormatoLecturaException e) {
                rechazar(ex, e.getMessage());
                return;
            }
            mensajesRecibidos.incrementAndGet();
            try {
                for (Lectura l : lecturas) {
                    destino.recibir(l);
                    lecturasRecibidas.incrementAndGet();
                }
            } catch (RuntimeException e) {
                System.err.println("[Adquisicion] Error al entregar la lectura: " + e.getMessage());
                responder(ex, 500, "{\"error\":" + texto(e.getMessage()) + "}");
                return;
            }
            if (mostrarEnConsola) {
                System.out.println("[Adquisicion] " + lecturas.size() + " lecturas recibidas de "
                        + ex.getRemoteAddress().getAddress().getHostAddress());
            }
            responder(ex, 200, "{\"recibidas\":" + lecturas.size() + "}");
        }
    }

    private void atenderEstado(HttpExchange ex) throws IOException {
        try (ex) {
            responder(ex, 200, "{\"lecturas\":" + lecturasRecibidas.get()
                    + ",\"mensajes\":" + mensajesRecibidos.get()
                    + ",\"rechazados\":" + mensajesRechazados.get() + "}");
        }
    }

    private void rechazar(HttpExchange ex, String motivo) throws IOException {
        mensajesRechazados.incrementAndGet();
        System.err.println("[Adquisicion] Mensaje rechazado: " + motivo);
        responder(ex, 400, "{\"error\":" + texto(motivo) + "}");
    }

    private static String leerCuerpo(InputStream in) throws IOException {
        byte[] datos = in.readNBytes(TAMANO_MAXIMO + 1);
        if (datos.length > TAMANO_MAXIMO) {
            throw new FormatoLecturaException("El mensaje supera " + TAMANO_MAXIMO + " bytes");
        }
        return new String(datos, StandardCharsets.UTF_8);
    }

    private static void responder(HttpExchange ex, int codigo, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(codigo, bytes.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(bytes);
        }
    }

    private static String texto(String s) {
        String limpio = s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ");
        return "\"" + limpio + "\"";
    }
}
