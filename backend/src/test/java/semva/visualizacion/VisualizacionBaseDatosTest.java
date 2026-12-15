package semva.visualizacion;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import semva.almacenamiento.BaseDatos;
import semva.almacenamiento.Conexion;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Prueba de visualizacion y registro contra PostgreSQL, en la base aparte semva_test.
 * Si no hay conexion, se omite (igual que las demas pruebas con base de datos).
 */
class VisualizacionBaseDatosTest {

    static Conexion conexion;
    static final LocalDateTime T0 = LocalDateTime.of(2026, 12, 14, 8, 0);

    ServicioVisualizacion servicio;
    RegistroLectura registro;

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
        Assumptions.assumeTrue(disponible, "Sin base de datos de prueba: " + motivo);
        new BaseDatos(conexion).inicializar();
    }

    @BeforeEach
    void limpiar() throws Exception {
        try (Connection c = conexion.abrir(); Statement s = c.createStatement()) {
            s.execute("TRUNCATE alerta, lectura, umbral RESTART IDENTITY CASCADE");
        }
        servicio = new ServicioVisualizacion(conexion);
        registro = new RegistroLectura(conexion);
    }

    private ResultadoRegistro reg(int nodo, int variable, String valor, int minuto) {
        return registro.registrar(nodo, variable, new BigDecimal(valor), T0.plusMinutes(minuto));
    }

    @Test
    void registrarGuardaYGeneraAlertaSiPasaElUmbral() {
        servicio.guardarUmbral(1, new BigDecimal("10"), new BigDecimal("35"));
        var normal = reg(1, 1, "25", 0);
        assertEquals(ResultadoRegistro.Estado.GUARDADA, normal.estado());
        assertTrue(normal.alerta().isEmpty());
        var alta = reg(1, 1, "40", 1);
        assertEquals(ResultadoRegistro.Estado.GUARDADA, alta.estado());
        assertTrue(alta.alerta().isPresent());
        assertEquals(1, servicio.alertasPorVariable(T0, T0.plusHours(1), null).get("Temperatura"));
    }

    @Test
    void registrarRechazaDatosInvalidosYDuplicados() {
        assertEquals(ResultadoRegistro.Estado.INVALIDA, registro.registrar(null, 1, BigDecimal.ONE, T0).estado());
        assertEquals(ResultadoRegistro.Estado.INVALIDA, registro.registrar(1, null, BigDecimal.ONE, T0).estado());
        assertEquals(ResultadoRegistro.Estado.INVALIDA, registro.registrar(99, 1, BigDecimal.ONE, T0).estado());
        assertEquals(ResultadoRegistro.Estado.INVALIDA, registro.registrar(1, 99, BigDecimal.ONE, T0).estado());
        var fuera = reg(1, 1, "500", 0);
        assertEquals(ResultadoRegistro.Estado.INVALIDA, fuera.estado());
        assertTrue(fuera.mensaje().contains("rango"));
        assertEquals(ResultadoRegistro.Estado.GUARDADA, reg(1, 1, "20", 0).estado());
        assertEquals(ResultadoRegistro.Estado.DUPLICADA, reg(1, 1, "21", 0).estado());
    }

    @Test
    void consultaFiltraPorVariableYNodo() {
        reg(1, 1, "20", 0);
        reg(1, 2, "60", 0);
        reg(2, 1, "22", 0);
        var hasta = T0.plusHours(1);
        assertEquals(3, servicio.consultar(new FiltroConsulta(T0, hasta, null, null)).size());
        assertEquals(2, servicio.consultar(new FiltroConsulta(T0, hasta, 1, null)).size());
        assertEquals(1, servicio.consultar(new FiltroConsulta(T0, hasta, 1, 2)).size());
        assertTrue(servicio.consultar(new FiltroConsulta(T0.plusDays(5), T0.plusDays(6), null, null)).isEmpty());
    }

    @Test
    void periodoGuardadoYPorDefecto() {
        assertNull(servicio.periodoGuardado()[0]);
        assertNotNull(servicio.periodoPorDefecto()[0]);
        reg(1, 1, "20", 0);
        reg(1, 1, "21", 30);
        assertEquals(T0, servicio.periodoGuardado()[0]);
        assertEquals(T0.plusMinutes(30), servicio.periodoGuardado()[1]);
    }

    @Test
    void reporteYDashboardConDatosYSinDatos() {
        servicio.guardarUmbral(1, new BigDecimal("10"), new BigDecimal("35"));
        reg(1, 1, "20", 0);
        reg(1, 2, "60", 0);
        reg(2, 1, "40", 0);
        var hasta = T0.plusHours(1);

        var r = servicio.reporte(T0, hasta, null);
        assertEquals(3, r.totalLecturas());
        assertEquals(1, r.totalAlertas());
        assertEquals("Todos los nodos", r.nodo());
        var soloNodo1 = servicio.reporte(T0, hasta, 1);
        assertEquals(2, soloNodo1.totalLecturas());
        assertEquals(0, soloNodo1.totalAlertas());
        assertEquals("Nodo 1", soloNodo1.nodo());
        assertEquals(1, servicio.reporte(T0, hasta, 2).totalAlertas());

        var d = servicio.dashboard(T0, hasta, null, 1, 1, 2);
        assertEquals(3, d.totalLecturas());
        assertEquals(1, d.totalAlertas());
        assertEquals(2, d.promedioPorNodo().size());
        assertEquals(1, d.dispersion().size());
        assertEquals(1L, d.alertasPorVariable().get("Temperatura"));
        assertTrue(d.milisegundos() >= 0);

        var vacio = servicio.dashboard(T0.plusDays(3), T0.plusDays(4), null, 1, 1, 2);
        assertEquals(0, vacio.totalLecturas());
        assertTrue(vacio.promedioPorNodo().isEmpty());
        assertTrue(vacio.histograma().isEmpty());
        assertTrue(vacio.dispersion().isEmpty());
        assertEquals(0, servicio.reporte(T0.plusDays(3), T0.plusDays(4), null).totalLecturas());
    }

    @Test
    void exportarCsvEscribeElArchivo(@TempDir Path carpeta) throws IOException {
        reg(1, 1, "20", 0);
        reg(1, 1, "21", 1);
        Path destino = carpeta.resolve("lecturas.csv");
        int n = servicio.exportarCsv(new FiltroConsulta(T0, T0.plusHours(1), 1, 1), destino);
        assertEquals(2, n);
        assertTrue(Files.readString(destino).contains("20"));
    }

    @Test
    void umbralSeGuardaYSeLee() {
        assertTrue(servicio.umbral(1).isEmpty());
        servicio.guardarUmbral(1, new BigDecimal("5"), new BigDecimal("30"));
        var u = servicio.umbral(1).orElseThrow();
        assertEquals(0, new BigDecimal("5").compareTo(u.minimo()));
        assertEquals(0, new BigDecimal("30").compareTo(u.maximo()));
    }
}
