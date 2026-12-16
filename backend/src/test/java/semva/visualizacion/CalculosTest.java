package semva.visualizacion;

import org.junit.jupiter.api.Test;
import semva.modelo.Lectura;
import semva.modelo.Variable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CalculosTest {

    static final LocalDateTime T0 = LocalDateTime.of(2026, 12, 14, 8, 0);
    static final Variable TEMP = new Variable(1, "Temperatura", "°C", new BigDecimal("-40"), new BigDecimal("85"));
    static final Variable HUM = new Variable(2, "Humedad", "%", BigDecimal.ZERO, new BigDecimal("100"));

    static Lectura l(int nodo, int variable, String valor, int minuto) {
        return Lectura.nueva(nodo, variable, new BigDecimal(valor), T0.plusMinutes(minuto));
    }

    @Test
    void resumenPorVariableIncluyeVariablesSinLecturas() {
        var r = Calculos.resumenPorVariable(List.of(l(1, 1, "20", 0), l(1, 1, "30", 5), l(2, 1, "25", 5)), List.of(TEMP, HUM));
        assertEquals(2, r.size());
        assertEquals(3, r.get(0).lecturas());
        assertEquals(new BigDecimal("20"), r.get(0).minimo());
        assertEquals(new BigDecimal("30"), r.get(0).maximo());
        assertEquals(new BigDecimal("25.00"), r.get(0).promedio());
        assertEquals(0, r.get(1).lecturas());
        assertNull(r.get(1).minimo());
        assertNull(r.get(1).promedio());
    }

    @Test
    void promedioPorNodoSoloDeLaVariableElegida() {
        var r = Calculos.promedioPorNodo(List.of(l(2, 1, "10", 0), l(2, 1, "11", 1), l(1, 1, "30", 0), l(1, 2, "99", 0)), 1);
        assertEquals(2, r.size());
        assertEquals(1, r.get(0).idNodo());
        assertEquals(new BigDecimal("30.00"), r.get(0).promedio());
        assertEquals(new BigDecimal("10.50"), r.get(1).promedio());
        assertEquals(2, r.get(1).lecturas());
    }

    @Test
    void promedioPorNodoSinLecturasEsListaVacia() {
        assertTrue(Calculos.promedioPorNodo(List.of(), 1).isEmpty());
    }

    @Test
    void seriePorHoraAgrupaPorHoraYNodo() {
        var serie = Calculos.seriePorHora(List.of(l(1, 1, "10", 0), l(1, 1, "20", 30), l(1, 1, "40", 60), l(2, 1, "5", 0)), 1);
        assertEquals(2, serie.size());
        var nodo1 = serie.get(1);
        assertEquals(2, nodo1.size());
        assertEquals(new BigDecimal("15.00"), nodo1.get(0).promedio());
        assertEquals(2, nodo1.get(0).lecturas());
        assertEquals(T0.withMinute(0).plusHours(1), nodo1.get(1).hora());
        assertEquals(new BigDecimal("40.00"), nodo1.get(1).promedio());
    }

    @Test
    void histogramaCuentaTodasLasLecturasYIncluyeElMaximo() {
        var lecturas = List.of(l(1, 1, "0", 0), l(1, 1, "5", 1), l(1, 1, "10", 2), l(1, 1, "10", 3));
        var h = Calculos.histograma(lecturas, 1, 2);
        assertEquals(2, h.size());
        assertEquals(1, h.get(0).frecuencia());
        assertEquals(3, h.get(1).frecuencia());
        assertEquals(10.0, h.get(1).hasta());
        assertEquals(4, h.stream().mapToLong(Calculos.Intervalo::frecuencia).sum());
    }

    @Test
    void histogramaSinDatosOConValoresIgualesNoFalla() {
        assertTrue(Calculos.histograma(List.of(), 1, 10).isEmpty());
        var uno = Calculos.histograma(List.of(l(1, 1, "7", 0), l(2, 1, "7", 0)), 1, 10);
        assertEquals(1, uno.size());
        assertEquals(2, uno.get(0).frecuencia());
        assertThrows(IllegalArgumentException.class, () -> Calculos.histograma(List.of(), 1, 0));
    }

    @Test
    void dispersionUneDosVariablesDelMismoNodoYMomento() {
        var lecturas = List.of(l(1, 1, "20", 0), l(1, 2, "60", 0), l(1, 1, "21", 5), l(2, 2, "50", 0));
        var d = Calculos.dispersion(lecturas, 1, 2);
        assertEquals(1, d.size());
        assertEquals(new BigDecimal("20"), d.get(0).x());
        assertEquals(new BigDecimal("60"), d.get(0).y());
    }
}
