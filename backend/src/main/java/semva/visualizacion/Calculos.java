package semva.visualizacion;

import semva.modelo.Lectura;
import semva.modelo.Variable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Calculos que alimentan el reporte y el dashboard (ALG-05 y ALG-06): minimo, maximo, promedio,
 * conteos, serie por hora y frecuencias por intervalos. Los valores calculados no se guardan:
 * se calculan al consultar.
 *
 * PROVISIONAL: cuando el modulo de procesamiento (Dave) entregue sus calculos, esta clase se
 * reemplaza por ellos. No usa la base de datos, asi que se prueba sola con datos simulados.
 */
public final class Calculos {

    private Calculos() { }

    /** Resumen de una variable en el periodo; minimo, maximo y promedio son null si no hay lecturas. */
    public record ResumenVariable(Variable variable, long lecturas, BigDecimal minimo, BigDecimal maximo,
                                  BigDecimal promedio) { }

    public record PromedioNodo(int idNodo, long lecturas, BigDecimal promedio) { }

    public record PuntoHora(LocalDateTime hora, BigDecimal promedio, int lecturas) { }

    /** Intervalo [desde, hasta) del histograma (el ultimo incluye el maximo) y cuantas lecturas caen en el. */
    public record Intervalo(double desde, double hasta, long frecuencia) { }

    public record PuntoDispersion(int idNodo, BigDecimal x, BigDecimal y, LocalDateTime fechaHora) { }

    /** Un resumen por cada variable de la lista, en el mismo orden (aunque no tenga lecturas). */
    public static List<ResumenVariable> resumenPorVariable(List<Lectura> lecturas, List<Variable> variables) {
        Map<Integer, List<Lectura>> porVariable = new HashMap<>();
        for (Lectura l : lecturas) {
            porVariable.computeIfAbsent(l.idVariable(), k -> new ArrayList<>()).add(l);
        }
        List<ResumenVariable> resumen = new ArrayList<>();
        for (Variable v : variables) {
            List<Lectura> propias = porVariable.getOrDefault(v.id(), List.of());
            if (propias.isEmpty()) {
                resumen.add(new ResumenVariable(v, 0, null, null, null));
                continue;
            }
            BigDecimal min = null;
            BigDecimal max = null;
            BigDecimal suma = BigDecimal.ZERO;
            for (Lectura l : propias) {
                min = min == null || l.valor().compareTo(min) < 0 ? l.valor() : min;
                max = max == null || l.valor().compareTo(max) > 0 ? l.valor() : max;
                suma = suma.add(l.valor());
            }
            resumen.add(new ResumenVariable(v, propias.size(), min, max, promedio(suma, propias.size())));
        }
        return resumen;
    }

    /** Promedio de la variable en cada nodo que tenga lecturas, ordenado por nodo. */
    public static List<PromedioNodo> promedioPorNodo(List<Lectura> lecturas, int idVariable) {
        Map<Integer, BigDecimal> sumas = new TreeMap<>();
        Map<Integer, Integer> cuentas = new HashMap<>();
        for (Lectura l : lecturas) {
            if (l.idVariable() != idVariable) {
                continue;
            }
            sumas.merge(l.idNodo(), l.valor(), BigDecimal::add);
            cuentas.merge(l.idNodo(), 1, Integer::sum);
        }
        List<PromedioNodo> lista = new ArrayList<>();
        for (Map.Entry<Integer, BigDecimal> e : sumas.entrySet()) {
            int n = cuentas.get(e.getKey());
            lista.add(new PromedioNodo(e.getKey(), n, promedio(e.getValue(), n)));
        }
        return lista;
    }

    /** Serie por hora: promedio de cada hora, para cada nodo (nodo -> puntos ordenados por hora). */
    public static Map<Integer, List<PuntoHora>> seriePorHora(List<Lectura> lecturas, int idVariable) {
        Map<Integer, Map<LocalDateTime, BigDecimal[]>> acumulado = new TreeMap<>();   // {suma, cuenta}
        for (Lectura l : lecturas) {
            if (l.idVariable() != idVariable) {
                continue;
            }
            LocalDateTime hora = l.fechaHora().truncatedTo(ChronoUnit.HOURS);
            BigDecimal[] celda = acumulado.computeIfAbsent(l.idNodo(), k -> new TreeMap<>())
                    .computeIfAbsent(hora, k -> new BigDecimal[] {BigDecimal.ZERO, BigDecimal.ZERO});
            celda[0] = celda[0].add(l.valor());
            celda[1] = celda[1].add(BigDecimal.ONE);
        }
        Map<Integer, List<PuntoHora>> serie = new LinkedHashMap<>();
        for (Map.Entry<Integer, Map<LocalDateTime, BigDecimal[]>> nodo : acumulado.entrySet()) {
            List<PuntoHora> puntos = new ArrayList<>();
            for (Map.Entry<LocalDateTime, BigDecimal[]> h : nodo.getValue().entrySet()) {
                int n = h.getValue()[1].intValue();
                puntos.add(new PuntoHora(h.getKey(), promedio(h.getValue()[0], n), n));
            }
            serie.put(nodo.getKey(), puntos);
        }
        return serie;
    }

    /**
     * Frecuencias por intervalos de igual ancho entre el minimo y el maximo de la variable.
     * Lista vacia si no hay lecturas; si todas valen lo mismo, un solo intervalo.
     */
    public static List<Intervalo> histograma(List<Lectura> lecturas, int idVariable, int intervalos) {
        if (intervalos < 1) {
            throw new IllegalArgumentException("Debe haber al menos un intervalo");
        }
        List<Double> valores = new ArrayList<>();
        for (Lectura l : lecturas) {
            if (l.idVariable() == idVariable) {
                valores.add(l.valor().doubleValue());
            }
        }
        if (valores.isEmpty()) {
            return List.of();
        }
        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        for (double v : valores) {
            min = Math.min(min, v);
            max = Math.max(max, v);
        }
        if (min == max) {
            return List.of(new Intervalo(min, max, valores.size()));
        }
        double ancho = (max - min) / intervalos;
        long[] frecuencias = new long[intervalos];
        for (double v : valores) {
            frecuencias[Math.min(intervalos - 1, (int) ((v - min) / ancho))]++;
        }
        List<Intervalo> lista = new ArrayList<>();
        for (int i = 0; i < intervalos; i++) {
            lista.add(new Intervalo(min + i * ancho, i == intervalos - 1 ? max : min + (i + 1) * ancho, frecuencias[i]));
        }
        return lista;
    }

    /** Pares (variable X, variable Y) medidos por el mismo nodo en la misma fecha-hora. */
    public static List<PuntoDispersion> dispersion(List<Lectura> lecturas, int idX, int idY) {
        Map<String, Lectura> xs = new HashMap<>();
        for (Lectura l : lecturas) {
            if (l.idVariable() == idX) {
                xs.put(l.idNodo() + "|" + l.fechaHora(), l);
            }
        }
        List<PuntoDispersion> puntos = new ArrayList<>();
        for (Lectura l : lecturas) {
            if (l.idVariable() != idY) {
                continue;
            }
            Lectura x = xs.get(l.idNodo() + "|" + l.fechaHora());
            if (x != null) {
                puntos.add(new PuntoDispersion(l.idNodo(), x.valor(), l.valor(), l.fechaHora()));
            }
        }
        return puntos;
    }

    private static BigDecimal promedio(BigDecimal suma, int cantidad) {
        return suma.divide(BigDecimal.valueOf(cantidad), 2, RoundingMode.HALF_UP);
    }
}
