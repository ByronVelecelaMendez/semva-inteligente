package semva.visualizacion;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class FechasYFiltroTest {

    @Test
    void leeFechasEnVariosFormatos() {
        assertEquals(LocalDateTime.of(2026, 12, 14, 0, 0), Fechas.leer("2026-12-14", false, "Desde"));
        assertEquals(LocalDateTime.of(2026, 12, 14, 23, 59, 59), Fechas.leer("2026-12-14", true, "Hasta"));
        assertEquals(LocalDateTime.of(2026, 12, 14, 8, 30), Fechas.leer("2026-12-14 08:30", false, "Desde"));
        assertEquals(LocalDateTime.of(2026, 12, 14, 8, 30, 59), Fechas.leer("2026-12-14 08:30", true, "Hasta"));
        assertEquals(LocalDateTime.of(2026, 12, 14, 8, 30, 15), Fechas.leer("2026-12-14T08:30:15", false, "Desde"));
    }

    @Test
    void fechaMalEscritaDaMensajeConElNombreDelCampo() {
        var e = assertThrows(IllegalArgumentException.class, () -> Fechas.leer("ayer", false, "Desde"));
        assertTrue(e.getMessage().contains("Desde"));
        assertThrows(IllegalArgumentException.class, () -> Fechas.leer("  ", false, "Hasta"));
    }

    @Test
    void textoDeFechas() {
        var f = LocalDateTime.of(2026, 12, 14, 8, 5, 9);
        assertEquals("2026-12-14 08:05", Fechas.texto(f));
        assertEquals("2026-12-14 08:05:09", Fechas.textoConSegundos(f));
    }

    @Test
    void filtroRechazaPeriodoAlReves() {
        var a = LocalDateTime.of(2026, 12, 14, 8, 0);
        assertThrows(IllegalArgumentException.class, () -> new FiltroConsulta(a.plusHours(1), a, null, null));
        assertThrows(IllegalArgumentException.class, () -> new FiltroConsulta(null, a, null, null));
        assertDoesNotThrow(() -> new FiltroConsulta(a, a, 1, 2));
    }
}
