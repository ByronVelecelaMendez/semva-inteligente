package semva.web;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Pruebas del escritor de JSON de la versión web (no necesitan base de datos). */
class JsonTest {

    @Test
    void escribeTextoConCaracteresEspecialesEscapados() {
        assertEquals("\"a\\\"b\\\\c\\nd\"", Json.escribir("a\"b\\c\nd"));
    }

    @Test
    void escribeNumerosNulosYBooleanos() {
        assertEquals("26.90", Json.escribir(new BigDecimal("26.90")));
        assertEquals("null", Json.escribir(null));
        assertEquals("true", Json.escribir(true));
        assertEquals("null", Json.escribir(Double.NaN));
    }

    @Test
    void escribeFechasSinLaLetraT() {
        assertEquals("\"2026-12-14 08:00:00\"", Json.escribir(LocalDateTime.of(2026, 12, 14, 8, 0)));
    }

    @Test
    void escribeMapasYListasAnidados() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("nombre", "Temperatura °C");
        m.put("valores", List.of(1, 2));
        assertEquals("{\"nombre\":\"Temperatura °C\",\"valores\":[1,2]}", Json.escribir(m));
    }
}
