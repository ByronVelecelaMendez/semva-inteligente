package semva.almacenamiento;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import semva.modelo.Lectura;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Pruebas de la exportacion a CSV (base de datos de pruebas semva_test). */
class ExportadorCsvTest {

    static Conexion conexion;
    static LecturaRepositorio lecturas;
    static ExportadorCsv exportador;

    static final LocalDateTime T0 = LocalDateTime.of(2026, 12, 14, 8, 0);

    @TempDir
    Path carpeta;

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
        exportador = new ExportadorCsv(conexion);
    }

    @BeforeEach
    void limpiar() throws Exception {
        try (Connection c = conexion.abrir(); Statement st = c.createStatement()) {
            st.execute("TRUNCATE alerta, lectura, umbral RESTART IDENTITY CASCADE");
        }
    }

    @Test
    void exportaEncabezadoYFilasEnOrden() throws Exception {
        lecturas.guardar(Lectura.nueva(1, 2, new BigDecimal("70.5"), T0.plusHours(1)));
        lecturas.guardar(Lectura.nueva(1, 1, new BigDecimal("27.40"), T0));
        Path archivo = carpeta.resolve("historico.csv");

        int total = exportador.exportar(T0, T0.plusDays(1), null, null, archivo);

        assertEquals(2, total);
        List<String> lineas = Files.readAllLines(archivo, StandardCharsets.UTF_8);
        assertEquals("id_lectura,nodo,variable,unidad,valor,fecha_hora", lineas.get(0).replace("\uFEFF", ""));
        assertEquals(3, lineas.size());
        // ordenado por fecha-hora: primero la temperatura de las 08:00
        assertTrue(lineas.get(1).contains("Nodo 1,Temperatura,"));
        assertTrue(lineas.get(1).endsWith(",27.40,2026-12-14T08:00"));
        assertTrue(lineas.get(2).contains("Nodo 1,Humedad,%,70.50"));
    }

    @Test
    void empiezaConBomYConservaElSimboloDeGrados() throws Exception {
        lecturas.guardar(Lectura.nueva(1, 1, new BigDecimal("27.40"), T0));
        Path archivo = carpeta.resolve("bom.csv");
        exportador.exportar(T0, T0.plusDays(1), null, null, archivo);

        byte[] bytes = Files.readAllBytes(archivo);
        // los tres primeros bytes son la marca UTF-8 que Excel necesita
        assertEquals((byte) 0xEF, bytes[0]);
        assertEquals((byte) 0xBB, bytes[1]);
        assertEquals((byte) 0xBF, bytes[2]);
        assertTrue(new String(bytes, StandardCharsets.UTF_8).contains("Temperatura,\u00B0C,27.40"));
    }

    @Test
    void respetaElPeriodoYLosFiltros() throws Exception {
        lecturas.guardar(Lectura.nueva(1, 1, new BigDecimal("25"), T0));
        lecturas.guardar(Lectura.nueva(2, 1, new BigDecimal("26"), T0.plusHours(1)));
        lecturas.guardar(Lectura.nueva(1, 2, new BigDecimal("60"), T0.plusHours(2)));
        lecturas.guardar(Lectura.nueva(1, 1, new BigDecimal("27"), T0.plusDays(5)));
        Path archivo = carpeta.resolve("filtrado.csv");

        assertEquals(3, exportador.exportar(T0, T0.plusDays(1), null, null, archivo));
        assertEquals(2, exportador.exportar(T0, T0.plusDays(1), 1, null, archivo));
        assertEquals(1, exportador.exportar(T0, T0.plusDays(1), 1, 2, archivo));
        // sin lecturas: solo queda el encabezado
        assertEquals(0, exportador.exportar(T0.plusDays(20), T0.plusDays(21), null, null, archivo));
        assertEquals(1, Files.readAllLines(archivo, StandardCharsets.UTF_8).size());
    }

    @Test
    void rechazaPeriodoInvalidoYDestinoAusente() {
        assertThrows(IllegalArgumentException.class,
                () -> exportador.exportar(T0.plusDays(1), T0, null, null, carpeta.resolve("x.csv")));
        assertThrows(IllegalArgumentException.class,
                () -> exportador.exportar(T0, T0.plusDays(1), null, null, null));
    }

    @Test
    void escapaTextosConComasYComillas() {
        assertEquals("abc", ExportadorCsv.campo("abc"));
        assertEquals("\"a,b\"", ExportadorCsv.campo("a,b"));
        assertEquals("\"di \"\"hola\"\"\"", ExportadorCsv.campo("di \"hola\""));
        assertEquals("", ExportadorCsv.campo(null));
    }
}
