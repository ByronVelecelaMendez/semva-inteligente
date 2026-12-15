package semva.visualizacion;

import org.junit.jupiter.api.Test;
import semva.modelo.Lectura;
import semva.modelo.Variable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ReporteR01Test {

    static final LocalDateTime T0 = LocalDateTime.of(2026, 12, 14, 8, 0);
    static final List<Variable> VARIABLES = List.of(
            new Variable(1, "Temperatura", "°C", new BigDecimal("-40"), new BigDecimal("85")),
            new Variable(2, "Humedad", "%", BigDecimal.ZERO, new BigDecimal("100")));

    @Test
    void totalesYFilasPorVariable() {
        var lecturas = List.of(Lectura.nueva(1, 1, new BigDecimal("20"), T0), Lectura.nueva(1, 1, new BigDecimal("40"), T0.plusMinutes(1)));
        var r = ReporteR01.generar(T0, T0.plusHours(1), "Todos los nodos", lecturas, VARIABLES, Map.of("Temperatura", 3L));
        assertEquals(2, r.filas().size());
        assertEquals(2, r.totalLecturas());
        assertEquals(3, r.totalAlertas());
        assertEquals(new BigDecimal("30.00"), r.filas().get(0).promedio());
        assertEquals(0, r.filas().get(1).lecturas());
        assertNull(r.filas().get(1).maximo());
    }

    @Test
    void periodoSinDatosGeneraReporteConCeros() {
        var r = ReporteR01.generar(T0, T0.plusHours(1), "Nodo 1", List.of(), VARIABLES, Map.of());
        assertEquals(0, r.totalLecturas());
        assertEquals(0, r.totalAlertas());
        assertEquals(2, r.filas().size());
    }

    @Test
    void csvTrae_encabezados_tildesYTotal() {
        var r = ReporteR01.generar(T0, T0.plusHours(1), "Todos los nodos",
                List.of(Lectura.nueva(1, 1, new BigDecimal("20"), T0)), VARIABLES, Map.of());
        String csv = r.aCsv();
        assertTrue(csv.startsWith("﻿"));
        assertTrue(csv.contains("Reporte R-01"));
        assertTrue(csv.contains("variable,unidad,lecturas,minimo,promedio,maximo,alertas"));
        assertTrue(csv.contains("Temperatura,°C,1,20,20.00,20,0"));
        assertTrue(csv.contains("TOTAL,,1,,,,0"));
    }
}
