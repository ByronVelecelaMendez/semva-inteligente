package semva.visualizacion;

import java.util.List;
import java.util.Map;

/**
 * Todo lo que necesitan los cinco graficos del dashboard para un periodo, ya calculado.
 *
 * @param promedioPorNodo    RD-01 (barras): promedio de la variable elegida en cada nodo
 * @param seriePorHora       RD-02 (lineas): promedio por hora de la variable elegida, una serie por nodo
 * @param alertasPorVariable RD-03 (circular): cantidad de alertas por nombre de variable
 * @param histograma         RD-04 (histograma): frecuencias por intervalos de la variable elegida
 * @param dispersion         RD-05 (dispersion): pares de dos variables medidas en el mismo nodo y momento
 * @param milisegundos       cuanto tardo en consultar y calcular todo (medicion del plan de pruebas)
 */
public record DatosDashboard(long totalLecturas, long totalAlertas,
                             List<Calculos.PromedioNodo> promedioPorNodo,
                             Map<Integer, List<Calculos.PuntoHora>> seriePorHora,
                             Map<String, Long> alertasPorVariable,
                             List<Calculos.Intervalo> histograma,
                             List<Calculos.PuntoDispersion> dispersion,
                             double milisegundos) { }
