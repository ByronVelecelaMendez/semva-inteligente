package semva.adquisicion;

import semva.modelo.Lectura;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Simulador de lecturas (reemplaza al sensor mientras no esta el ESP32).
 *
 * Genera temperatura, humedad y luminosidad para varios nodos en el formato
 * comun. Cada valor sigue una caminata aleatoria a partir del valor anterior
 * del mismo nodo, para que las series se parezcan a un ambiente real y no sean
 * saltos al azar. Con probabilidadAnomalia &gt; 0 algunas lecturas salen fuera de
 * lo normal (muy altas o muy bajas) para poder probar las alertas.
 */
public class SimuladorSensores {

    private final int cantidadNodos;
    private final double probabilidadAnomalia;
    private final Random azar;
    /** Ultimo valor de cada nodo y variable: [nodo-1][ordinal de la variable]. */
    private final double[][] ultimo;

    public SimuladorSensores(int cantidadNodos) {
        this(cantidadNodos, 0.0, new Random());
    }

    public SimuladorSensores(int cantidadNodos, double probabilidadAnomalia, Random azar) {
        if (cantidadNodos < 1) {
            throw new IllegalArgumentException("Debe haber al menos un nodo");
        }
        if (probabilidadAnomalia < 0 || probabilidadAnomalia > 1) {
            throw new IllegalArgumentException("La probabilidad de anomalia debe estar entre 0 y 1");
        }
        this.cantidadNodos = cantidadNodos;
        this.probabilidadAnomalia = probabilidadAnomalia;
        this.azar = azar;
        VariableAmbiental[] variables = VariableAmbiental.values();
        this.ultimo = new double[cantidadNodos][variables.length];
        for (int n = 0; n < cantidadNodos; n++) {
            for (VariableAmbiental v : variables) {
                double centro = (v.minimoSimulado() + v.maximoSimulado()) / 2;
                double ancho = v.maximoSimulado() - v.minimoSimulado();
                ultimo[n][v.ordinal()] = centro + (azar.nextDouble() - 0.5) * ancho * 0.3;
            }
        }
    }

    public int cantidadNodos() {
        return cantidadNodos;
    }

    /**
     * Genera una lectura por cada nodo y variable, todas con la misma fecha-hora
     * (truncada a segundos, igual que la columna fecha_hora).
     */
    public List<Lectura> generar(LocalDateTime instante) {
        LocalDateTime fecha = instante.truncatedTo(ChronoUnit.SECONDS);
        List<Lectura> lecturas = new ArrayList<>(cantidadNodos * VariableAmbiental.values().length);
        for (int n = 1; n <= cantidadNodos; n++) {
            for (VariableAmbiental v : VariableAmbiental.values()) {
                lecturas.add(Lectura.nueva(n, v.id(), v.redondear(siguienteValor(n, v)), fecha));
            }
        }
        return lecturas;
    }

    private double siguienteValor(int nodo, VariableAmbiental v) {
        double min = v.minimoSimulado();
        double max = v.maximoSimulado();
        double ancho = max - min;
        if (azar.nextDouble() < probabilidadAnomalia) {
            // Valor fuera de lo habitual (no se guarda como "ultimo" para no arrastrarlo)
            return azar.nextBoolean() ? max + ancho * 0.1 * azar.nextDouble()
                                      : Math.max(0, min - ancho * 0.1 * azar.nextDouble());
        }
        double paso = azar.nextGaussian() * ancho * 0.02;
        double valor = Math.min(max, Math.max(min, ultimo[nodo - 1][v.ordinal()] + paso));
        ultimo[nodo - 1][v.ordinal()] = valor;
        return valor;
    }
}
