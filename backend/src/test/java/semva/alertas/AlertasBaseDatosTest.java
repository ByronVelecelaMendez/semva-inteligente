package semva.alertas;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import semva.almacenamiento.BaseDatos;
import semva.almacenamiento.Conexion;
import semva.almacenamiento.LecturaRepositorio;
import semva.almacenamiento.UmbralRepositorio;
import semva.modelo.Lectura;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Prueba del modulo de alertas contra PostgreSQL, en la base APARTE semva_test
 * (igual que AlmacenamientoTest). Si esa base no existe o no hay conexion, se omite.
 */
class AlertasBaseDatosTest {

    static Conexion conexion;
    static LecturaRepositorio lecturas;
    static UmbralRepositorio umbrales;

    static final LocalDateTime T0 = LocalDateTime.of(2026, 12, 14, 8, 0);

    final List<ResultadoEvaluacion> mostradas = new ArrayList<>();
    ServicioAlertas servicio;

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
        umbrales = new UmbralRepositorio(conexion);
    }

    @BeforeEach
    void limpiar() throws Exception {
        try (Connection c = conexion.abrir(); Statement st = c.createStatement()) {
            st.execute("TRUNCATE alerta, lectura, umbral RESTART IDENTITY CASCADE");
        }
        umbrales.guardar(1, new BigDecimal("10"), new BigDecimal("35"));
        servicio = ServicioAlertas.conBaseDeDatos(conexion);
    }

    private ResultadoEvaluacion procesar(int nodo, int variable, String valor, int minuto) {
        Lectura guardada = lecturas.guardar(Lectura.nueva(nodo, variable, new BigDecimal(valor), T0.plusMinutes(minuto)))
                .orElseThrow();
        return servicio.procesar(guardada);
    }

    @Test
    void dentroDebajoEncimaYSinUmbral() {
        assertEquals(ResultadoEvaluacion.Estado.NORMAL, procesar(1, 1, "27.4", 0).estado());
        ResultadoEvaluacion baja = procesar(1, 1, "4.5", 1);
        ResultadoEvaluacion alta = procesar(2, 1, "38.2", 2);
        assertEquals(ResultadoEvaluacion.Estado.SIN_UMBRAL, procesar(1, 3, "850", 3).estado());

        assertNotNull(baja.alerta().orElseThrow().id());
        assertNotNull(alta.alerta().orElseThrow().id());

        var enBase = new semva.almacenamiento.AlertaRepositorio(conexion).listar(T0, T0.plusHours(1));
        assertEquals(2, enBase.size());
        assertEquals("BAJA", enBase.get(0).tipo());
        assertEquals("ALTA", enBase.get(1).tipo());

        Map<String, Long> conteo = servicio.contarPorVariable(T0, T0.plusHours(1));
        assertEquals(Map.of("Temperatura", 2L), conteo);
    }
}
