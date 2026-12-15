package semva.adquisicion;

import org.junit.jupiter.api.Test;
import semva.modelo.Lectura;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;

/** Pruebas de la conversion del mensaje del ESP32 al formato comun. */
class LecturaJsonTest {

    static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 14, 9, 30, 15);
    static final Supplier<LocalDateTime> RELOJ = () -> AHORA;

    @Test
    void leeUnArregloDeLecturas() {
        String json = """
                [ {"id_nodo": 1, "id_variable": 1, "valor": 27.4, "fecha_hora": "2026-12-14 08:00:00"},
                  {"id_nodo": 1, "id_variable": 2, "valor": 65, "fecha_hora": "2026-12-14T08:00:00"},
                  {"id_nodo": 1, "id_variable": 3, "valor": 1520.0, "fecha_hora": "2026-12-14 08:00:00"} ]
                """;
        List<Lectura> lecturas = LecturaJson.leer(json, RELOJ);
        assertEquals(3, lecturas.size());
        Lectura t = lecturas.get(0);
        assertEquals(1, t.idNodo());
        assertEquals(1, t.idVariable());
        assertEquals(new BigDecimal("27.4"), t.valor());
        assertEquals(LocalDateTime.of(2026, 12, 14, 8, 0), t.fechaHora());
        assertEquals(LocalDateTime.of(2026, 12, 14, 8, 0), lecturas.get(1).fechaHora());
    }

    @Test
    void leeUnSoloObjetoYUsaLaHoraDelServidorSiNoHayFecha() {
        List<Lectura> lecturas = LecturaJson.leer("{\"id_nodo\":2,\"id_variable\":3,\"valor\":800}", RELOJ);
        assertEquals(1, lecturas.size());
        assertEquals(AHORA, lecturas.get(0).fechaHora());

        lecturas = LecturaJson.leer("{\"id_nodo\":2,\"id_variable\":3,\"valor\":800,\"fecha_hora\":null}", RELOJ);
        assertEquals(AHORA, lecturas.get(0).fechaHora());
    }

    @Test
    void escribirYLeerDevuelveLaMismaLectura() {
        Lectura original = Lectura.nueva(4, 2, new BigDecimal("71.3"), LocalDateTime.of(2026, 12, 14, 10, 5, 9));
        Lectura leida = LecturaJson.leer(LecturaJson.escribir(List.of(original)), RELOJ).get(0);
        assertEquals(original, leida);
    }

    @Test
    void rechazaMensajesMalFormados() {
        String[] malos = {
                "", "   ", "[]", "hola", "{", "[{\"id_nodo\":1}",
                "{\"id_variable\":1,\"valor\":2}",                       // falta id_nodo
                "{\"id_nodo\":1,\"valor\":2}",                           // falta id_variable
                "{\"id_nodo\":1,\"id_variable\":1}",                     // falta valor
                "{\"id_nodo\":\"uno\",\"id_variable\":1,\"valor\":2}",   // id_nodo no numerico
                "{\"id_nodo\":1.5,\"id_variable\":1,\"valor\":2}",       // id_nodo no entero
                "{\"id_nodo\":1,\"id_variable\":1,\"valor\":\"27\"}",    // valor como texto
                "{\"id_nodo\":1,\"id_variable\":1,\"valor\":2,\"fecha_hora\":\"14/12/2026\"}",
                "{\"id_nodo\":1,\"id_variable\":1,\"valor\":2} basura",
        };
        for (String json : malos) {
            assertThrows(FormatoLecturaException.class, () -> LecturaJson.leer(json, RELOJ), "deberia rechazar: " + json);
        }
    }
}
