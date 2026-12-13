package semva.adquisicion;

import org.junit.jupiter.api.Test;
import semva.modelo.Lectura;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Pruebas del simulador de lecturas (modulo de adquisicion). */
class SimuladorSensoresTest {

    static final LocalDateTime T0 = LocalDateTime.of(2026, 12, 14, 8, 0, 0, 123_000_000);

    @Test
    void generaTresVariablesPorCadaNodoEnElFormatoComun() {
        SimuladorSensores sim = new SimuladorSensores(5, 0, new Random(7));
        List<Lectura> lecturas = sim.generar(T0);

        assertEquals(15, lecturas.size());
        Set<String> combinaciones = new HashSet<>();
        for (Lectura l : lecturas) {
            assertNull(l.id(), "una lectura nueva no tiene id");
            assertTrue(l.idNodo() >= 1 && l.idNodo() <= 5);
            assertTrue(l.idVariable() >= 1 && l.idVariable() <= 3);
            assertNotNull(l.valor());
            assertEquals(T0.withNano(0), l.fechaHora(), "la fecha se trunca a segundos");
            combinaciones.add(l.idNodo() + "-" + l.idVariable());
        }
        assertEquals(15, combinaciones.size(), "no se repite nodo + variable en un mismo instante");
    }

    @Test
    void sinAnomaliasLosValoresQuedanDentroDelRangoSimulado() {
        SimuladorSensores sim = new SimuladorSensores(3, 0, new Random(42));
        for (int i = 0; i < 500; i++) {
            for (Lectura l : sim.generar(T0.plusSeconds(i * 3L))) {
                VariableAmbiental v = VariableAmbiental.porId(l.idVariable());
                double valor = l.valor().doubleValue();
                assertTrue(valor >= v.minimoSimulado() && valor <= v.maximoSimulado(),
                        v.nombre() + " fuera de rango: " + valor);
                assertEquals(v.decimales(), l.valor().scale());
            }
        }
    }

    @Test
    void losValoresCambianDeFormaGradual() {
        SimuladorSensores sim = new SimuladorSensores(1, 0, new Random(3));
        double anterior = sim.generar(T0).get(0).valor().doubleValue();
        for (int i = 1; i < 200; i++) {
            double actual = sim.generar(T0.plusSeconds(i)).get(0).valor().doubleValue();
            assertTrue(Math.abs(actual - anterior) < 5, "salto de temperatura demasiado grande");
            anterior = actual;
        }
    }

    @Test
    void conAnomaliasAparecenValoresFueraDeLoNormal() {
        SimuladorSensores sim = new SimuladorSensores(5, 0.5, new Random(1));
        boolean hayAnomalia = false;
        for (int i = 0; i < 20 && !hayAnomalia; i++) {
            for (Lectura l : sim.generar(T0.plusSeconds(i))) {
                VariableAmbiental v = VariableAmbiental.porId(l.idVariable());
                double valor = l.valor().doubleValue();
                if (valor > v.maximoSimulado() || valor < v.minimoSimulado()) {
                    hayAnomalia = true;
                }
            }
        }
        assertTrue(hayAnomalia);
    }

    @Test
    void rechazaParametrosNoValidos() {
        assertThrows(IllegalArgumentException.class, () -> new SimuladorSensores(0));
        assertThrows(IllegalArgumentException.class, () -> new SimuladorSensores(2, 1.5, new Random()));
    }
}
