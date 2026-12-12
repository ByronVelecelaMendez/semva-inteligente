package semva.almacenamiento;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;
import semva.modelo.Alerta;
import semva.modelo.Lectura;
import semva.modelo.Umbral;
import semva.modelo.Variable;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pruebas del modulo de almacenamiento (P-codigos del manual de mantenimiento).
 * Usan una base de datos APARTE llamada semva_test, para no tocar los datos reales.
 * Si esa base no existe o no hay conexion, las pruebas se omiten.
 */
class AlmacenamientoTest {

    static Conexion conexion;
    static LecturaRepositorio lecturas;
    static UmbralRepositorio umbrales;
    static AlertaRepositorio alertas;
    static VariableRepositorio variables;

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
        umbrales = new UmbralRepositorio(conexion);
        alertas = new AlertaRepositorio(conexion);
        variables = new VariableRepositorio(conexion);
    }

    @BeforeEach
    void limpiar() throws Exception {
        try (Connection c = conexion.abrir(); Statement st = c.createStatement()) {
            st.execute("TRUNCATE alerta, lectura, umbral RESTART IDENTITY CASCADE");
        }
    }

    @Test
    void esquemaCreaTresVariablesYCincoNodos() {
        List<Variable> lista = variables.listar();
        assertEquals(3, lista.size());
        assertEquals("Temperatura", lista.get(0).nombre());
        // inicializar dos veces no duplica los datos iniciales
        new BaseDatos(conexion).inicializar();
        assertEquals(3, variables.listar().size());
    }

    @Test
    void guardaLecturaYDetectaDuplicado() {
        Lectura l = Lectura.nueva(1, 1, new BigDecimal("27.40"), T0);
        Optional<Lectura> guardada = lecturas.guardar(l);
        assertTrue(guardada.isPresent());
        assertNotNull(guardada.get().id());
        // mismo nodo, variable y fecha-hora: duplicado
        assertTrue(lecturas.guardar(l).isEmpty());
        // distinta variable en el mismo momento: permitido
        assertTrue(lecturas.guardar(Lectura.nueva(1, 2, new BigDecimal("70"), T0)).isPresent());
    }

    @Test
    void consultaPorPeriodoYFiltros() {
        lecturas.guardar(Lectura.nueva(1, 1, new BigDecimal("25"), T0));
        lecturas.guardar(Lectura.nueva(1, 2, new BigDecimal("70"), T0.plusHours(1)));
        lecturas.guardar(Lectura.nueva(2, 1, new BigDecimal("28"), T0.plusHours(2)));
        lecturas.guardar(Lectura.nueva(1, 1, new BigDecimal("30"), T0.plusDays(3)));

        // todo el primer dia, sin filtros
        List<Lectura> dia = lecturas.consultar(T0, T0.plusDays(1), null, null);
        assertEquals(3, dia.size());
        // el resultado viene ordenado por fecha-hora
        assertFalse(dia.get(0).fechaHora().isAfter(dia.get(1).fechaHora()));
        assertFalse(dia.get(1).fechaHora().isAfter(dia.get(2).fechaHora()));
        // filtro por variable
        assertEquals(2, lecturas.consultar(T0, T0.plusDays(1), 1, null).size());
        // filtro por nodo
        assertEquals(2, lecturas.consultar(T0, T0.plusDays(1), null, 1).size());
        // filtro por ambos
        assertEquals(1, lecturas.consultar(T0, T0.plusDays(1), 1, 2).size());
        // periodo sin registros
        assertTrue(lecturas.consultar(T0.plusDays(10), T0.plusDays(11), null, null).isEmpty());
        // los limites del periodo se incluyen
        assertEquals(1, lecturas.consultar(T0.plusDays(3), T0.plusDays(3), null, null).size());
    }

    @Test
    void periodoInvalidoSeRechaza() {
        assertThrows(IllegalArgumentException.class, () -> lecturas.consultar(T0.plusDays(1), T0, null, null));
    }

    @Test
    void umbralSeCreaYSeActualiza() {
        assertTrue(umbrales.obtener(1).isEmpty());
        umbrales.guardar(1, new BigDecimal("10"), new BigDecimal("35"));
        Umbral u = umbrales.obtener(1).orElseThrow();
        assertEquals(0, new BigDecimal("35").compareTo(u.maximo()));
        // actualizar: sigue habiendo un solo umbral por variable
        umbrales.guardar(1, new BigDecimal("12"), new BigDecimal("33"));
        assertEquals(0, new BigDecimal("33").compareTo(umbrales.obtener(1).orElseThrow().maximo()));
        assertThrows(IllegalArgumentException.class, () -> umbrales.guardar(1, new BigDecimal("40"), new BigDecimal("35")));
    }

    @Test
    void alertasSeGuardanYSeCuentanPorVariable() {
        Lectura t = lecturas.guardar(Lectura.nueva(1, 1, new BigDecimal("40"), T0)).orElseThrow();
        Lectura h = lecturas.guardar(Lectura.nueva(1, 2, new BigDecimal("10"), T0)).orElseThrow();
        Lectura t2 = lecturas.guardar(Lectura.nueva(2, 1, new BigDecimal("41"), T0)).orElseThrow();
        alertas.guardar(new Alerta(null, t.id(), "ALTA", "Temperatura alta", T0));
        alertas.guardar(new Alerta(null, h.id(), "BAJA", "Humedad baja", T0));
        alertas.guardar(new Alerta(null, t2.id(), "ALTA", "Temperatura alta", T0));

        assertEquals(3, alertas.listar(T0, T0.plusHours(1)).size());
        Map<String, Long> conteo = alertas.contarPorVariable(T0, T0.plusHours(1));
        assertEquals(2L, conteo.get("Temperatura"));
        assertEquals(1L, conteo.get("Humedad"));
        // una lectura no puede tener dos alertas
        assertThrows(AlmacenamientoException.class,
                () -> alertas.guardar(new Alerta(null, t.id(), "ALTA", "otra", T0)));
    }

    @Test
    void baseDeDatosRechazaDatosInvalidos() {
        // nodo inexistente
        assertThrows(AlmacenamientoException.class,
                () -> lecturas.guardar(Lectura.nueva(99, 1, new BigDecimal("20"), T0)));
        // variable inexistente
        assertThrows(AlmacenamientoException.class,
                () -> lecturas.guardar(Lectura.nueva(1, 99, new BigDecimal("20"), T0)));
    }
}
