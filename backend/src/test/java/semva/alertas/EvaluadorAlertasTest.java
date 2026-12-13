package semva.alertas;

import org.junit.jupiter.api.Test;
import semva.modelo.Alerta;
import semva.modelo.Lectura;
import semva.modelo.Umbral;
import semva.modelo.Variable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/** Pruebas de ALG-02 con datos simulados (no necesitan base de datos). */
class EvaluadorAlertasTest {

    static final LocalDateTime T0 = LocalDateTime.of(2026, 12, 14, 8, 0);
    static final Variable TEMPERATURA = new Variable(1, "Temperatura", "°C", new BigDecimal("-10"), new BigDecimal("60"));
    static final Optional<Umbral> UMBRAL = Optional.of(new Umbral(1, 1, new BigDecimal("10"), new BigDecimal("35")));

    final EvaluadorAlertas evaluador = new EvaluadorAlertas();

    static Lectura lectura(String valor) {
        return new Lectura(7L, 1, 1, new BigDecimal(valor), T0);
    }

    @Test
    void valorDentroDelUmbralNoGeneraAlerta() {
        ResultadoEvaluacion r = evaluador.evaluar(lectura("27.4"), UMBRAL, TEMPERATURA);
        assertEquals(ResultadoEvaluacion.Estado.NORMAL, r.estado());
        assertFalse(r.hayAlerta());
    }

    @Test
    void valoresIgualesAlLimiteNoGeneranAlerta() {
        assertFalse(evaluador.evaluar(lectura("10"), UMBRAL, TEMPERATURA).hayAlerta());
        assertFalse(evaluador.evaluar(lectura("35.00"), UMBRAL, TEMPERATURA).hayAlerta());
    }

    @Test
    void valorPorDebajoGeneraAlertaBaja() {
        ResultadoEvaluacion r = evaluador.evaluar(lectura("9.99"), UMBRAL, TEMPERATURA);
        assertEquals(ResultadoEvaluacion.Estado.BAJA, r.estado());
        Alerta a = r.alerta().orElseThrow();
        assertEquals("BAJA", a.tipo());
        assertEquals(7L, a.idLectura());
        assertEquals(T0, a.fechaHora());
        assertEquals("Temperatura baja: 9.99 °C en nodo 1 (minimo 10 °C)", a.mensaje());
    }

    @Test
    void valorPorEncimaGeneraAlertaAlta() {
        ResultadoEvaluacion r = evaluador.evaluar(lectura("38.2"), UMBRAL, TEMPERATURA);
        assertEquals(ResultadoEvaluacion.Estado.ALTA, r.estado());
        assertEquals("ALTA", r.alerta().orElseThrow().tipo());
        assertEquals("Temperatura alta: 38.2 °C en nodo 1 (maximo 35 °C)", r.mensaje());
    }

    @Test
    void variableSinUmbralNoGeneraAlerta() {
        ResultadoEvaluacion r = evaluador.evaluar(lectura("99"), Optional.empty(), TEMPERATURA);
        assertEquals(ResultadoEvaluacion.Estado.SIN_UMBRAL, r.estado());
        assertFalse(r.hayAlerta());
    }

    @Test
    void sinDatosDeLaVariableUsaSuId() {
        ResultadoEvaluacion r = evaluador.evaluar(lectura("40"), UMBRAL, null);
        assertTrue(r.mensaje().startsWith("Variable 1 alta: 40 en nodo 1"));
    }

    @Test
    void lecturaSinGuardarNoPuedeGenerarAlerta() {
        Lectura sinId = Lectura.nueva(1, 1, new BigDecimal("50"), T0);
        assertThrows(IllegalArgumentException.class, () -> evaluador.evaluar(sinId, UMBRAL, TEMPERATURA));
        // pero si esta dentro del rango no hace falta el id
        assertFalse(evaluador.evaluar(Lectura.nueva(1, 1, new BigDecimal("20"), T0), UMBRAL, TEMPERATURA).hayAlerta());
    }

    @Test
    void umbralDeOtraVariableEsUnError() {
        Optional<Umbral> deHumedad = Optional.of(new Umbral(2, 2, new BigDecimal("40"), new BigDecimal("80")));
        assertThrows(IllegalArgumentException.class, () -> evaluador.evaluar(lectura("20"), deHumedad, TEMPERATURA));
    }

    @Test
    void mensajeNoPasaDelLargoDeLaColumna() {
        Variable larga = new Variable(1, "X".repeat(300), "u", BigDecimal.ZERO, BigDecimal.TEN);
        String mensaje = evaluador.evaluar(lectura("50"), UMBRAL, larga).mensaje();
        assertEquals(EvaluadorAlertas.LARGO_MAXIMO_MENSAJE, mensaje.length());
    }
}
