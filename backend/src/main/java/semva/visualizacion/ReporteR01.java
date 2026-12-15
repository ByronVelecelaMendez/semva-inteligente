package semva.visualizacion;

import semva.modelo.Lectura;
import semva.modelo.Variable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Reporte R-01: por cada variable, cuantas lecturas hay en el periodo, su minimo, promedio y maximo,
 * y cuantas alertas se generaron. Se puede limitar a un nodo.
 */
public record ReporteR01(LocalDateTime desde, LocalDateTime hasta, String nodo, List<Fila> filas,
                         long totalLecturas, long totalAlertas) {

    /** Una fila del reporte (una variable). Minimo, promedio y maximo son null si no hay lecturas. */
    public record Fila(String variable, String unidad, long lecturas, BigDecimal minimo, BigDecimal promedio,
                       BigDecimal maximo, long alertas) { }

    /**
     * Arma el reporte con las lecturas del periodo (ya filtradas por nodo si corresponde) y el conteo de
     * alertas por nombre de variable. nodo es el texto a mostrar ("Todos los nodos" o "Nodo 2").
     */
    public static ReporteR01 generar(LocalDateTime desde, LocalDateTime hasta, String nodo,
                                     List<Lectura> lecturas, List<Variable> variables,
                                     Map<String, Long> alertasPorVariable) {
        List<Fila> filas = new ArrayList<>();
        long totalLecturas = 0;
        long totalAlertas = 0;
        for (Calculos.ResumenVariable r : Calculos.resumenPorVariable(lecturas, variables)) {
            long alertas = alertasPorVariable.getOrDefault(r.variable().nombre(), 0L);
            filas.add(new Fila(r.variable().nombre(), r.variable().unidad(), r.lecturas(), r.minimo(), r.promedio(),
                    r.maximo(), alertas));
            totalLecturas += r.lecturas();
            totalAlertas += alertas;
        }
        return new ReporteR01(desde, hasta, nodo, filas, totalLecturas, totalAlertas);
    }

    /** El reporte como CSV (UTF-8 con marca BOM para que Excel muestre bien las tildes y los grados). */
    public String aCsv() {
        StringBuilder sb = new StringBuilder("﻿");
        sb.append("Reporte R-01\n");
        sb.append("Periodo,").append(campo(Fechas.textoConSegundos(desde) + " a " + Fechas.textoConSegundos(hasta))).append('\n');
        sb.append("Nodo,").append(campo(nodo)).append("\n\n");
        sb.append("variable,unidad,lecturas,minimo,promedio,maximo,alertas\n");
        for (Fila f : filas) {
            sb.append(campo(f.variable())).append(',').append(campo(f.unidad())).append(',').append(f.lecturas()).append(',')
              .append(numero(f.minimo())).append(',').append(numero(f.promedio())).append(',')
              .append(numero(f.maximo())).append(',').append(f.alertas()).append('\n');
        }
        sb.append("TOTAL,,").append(totalLecturas).append(",,,,").append(totalAlertas).append('\n');
        return sb.toString();
    }

    private static String numero(BigDecimal valor) {
        return valor == null ? "" : valor.toPlainString();
    }

    private static String campo(String texto) {
        if (texto == null) {
            return "";
        }
        if (texto.contains(",") || texto.contains("\"") || texto.contains("\n")) {
            return "\"" + texto.replace("\"", "\"\"") + "\"";
        }
        return texto;
    }
}
