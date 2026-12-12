package semva.almacenamiento;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import semva.modelo.Alerta;
import semva.modelo.Lectura;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Statement;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/** Pruebas de la limpieza del historico (base de datos de pruebas semva_test). */
class LimpiezaHistoricoTest {

    static Conexion conexion;
    static LecturaRepositorio lecturas;
    static AlertaRepositorio alertas;
    static LimpiezaHistorico limpieza;

    static final LocalDateTime T0 = LocalDateTime.of(2026, 12, 14, 8, 0);

    @BeforeAll
    static void preparar() {
        String url = System.getenv().getOrDefault("SEMVA_TEST_DB_URL", "jdbc:postgresql://localhost:5432/semva_test");
        String usuario = System.getenv().getOrDefault("SEMVA_TEST_DB_USER", "semva");
        String clave = System.getenv().getOrDefault("SEMVA_TEST_DB_PASSWORD", "");
        conexion = new Conexion(url, usuario, clave);
        boolean disponible;
        String motivo = "";
        try (Connection c = conexion.abrir()) {
            disponible = true;
        } catch (Exception e) {
            disponible = false;
            motivo = e.getMessage();
        }
        Assumptions.assumeTrue(disponible, "No hay base de datos de pruebas disponible: " + motivo);
        new BaseDatos(conexion).inicializar();
        lecturas = new LecturaRepositorio(conexion);
        alertas = new AlertaRepositorio(conexion);
        limpieza = new LimpiezaHistorico(conexion);
    }

    @BeforeEach
    void limpiar() throws Exception {
        try (Connection c = conexion.abrir(); Statement st = c.createStatement()) {
            st.execute("TRUNCATE alerta, lectura, umbral RESTART IDENTITY CASCADE");
        }
    }

    @Test
    void eliminaSoloLasLecturasAnterioresYSusAlertas() {
        Lectura vieja = lecturas.guardar(Lectura.nueva(1, 1, new BigDecimal("40"), T0)).orElseThrow();
        lecturas.guardar(Lectura.nueva(1, 1, new BigDecimal("25"), T0.plusDays(1)));
        lecturas.guardar(Lectura.nueva(1, 1, new BigDecimal("26"), T0.plusDays(5)));
        alertas.guardar(new Alerta(null, vieja.id(), "ALTA", "Temperatura alta", T0));

        LocalDateTime limite = T0.plusDays(2);
        assertEquals(2, limpieza.contarAnterioresA(limite));
        // contar no borra
        assertEquals(3, lecturas.consultar(T0, T0.plusDays(10), null, null).size());

        assertEquals(2, limpieza.eliminarAnterioresA(limite));
        assertEquals(1, lecturas.consultar(T0, T0.plusDays(10), null, null).size());
        // la alerta de la lectura eliminada tambien desaparece
        assertTrue(alertas.listar(T0, T0.plusDays(10)).isEmpty());
    }

    @Test
    void laFechaLimiteNoSeElimina() {
        lecturas.guardar(Lectura.nueva(1, 1, new BigDecimal("25"), T0));
        assertEquals(0, limpieza.eliminarAnterioresA(T0));
        assertEquals(1, lecturas.consultar(T0, T0, null, null).size());
    }

    @Test
    void sinFechaLimiteSeRechaza() {
        assertThrows(IllegalArgumentException.class, () -> limpieza.eliminarAnterioresA(null));
        assertThrows(IllegalArgumentException.class, () -> limpieza.contarAnterioresA(null));
    }
}
