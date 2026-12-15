package semva.adquisicion;

import java.math.BigDecimal;

/**
 * Variables que mide cada nodo. El id coincide con el id_variable de la tabla
 * VARIABLE (datos iniciales de schema.sql: 1 Temperatura, 2 Humedad, 3 Luminosidad).
 * Los limites son los que usa el simulador para generar valores realistas.
 */
public enum VariableAmbiental {

    TEMPERATURA(1, "Temperatura", "°C", 15.0, 38.0, 1),
    HUMEDAD(2, "Humedad", "%", 30.0, 95.0, 1),
    LUMINOSIDAD(3, "Luminosidad", "lux", 0.0, 20000.0, 0);

    private final int id;
    private final String nombre;
    private final String unidad;
    private final double minimoSimulado;
    private final double maximoSimulado;
    private final int decimales;

    VariableAmbiental(int id, String nombre, String unidad, double minimoSimulado, double maximoSimulado, int decimales) {
        this.id = id;
        this.nombre = nombre;
        this.unidad = unidad;
        this.minimoSimulado = minimoSimulado;
        this.maximoSimulado = maximoSimulado;
        this.decimales = decimales;
    }

    public int id() { return id; }
    public String nombre() { return nombre; }
    public String unidad() { return unidad; }
    public double minimoSimulado() { return minimoSimulado; }
    public double maximoSimulado() { return maximoSimulado; }
    public int decimales() { return decimales; }

    /** Redondea un valor a los decimales de la variable (como lo entrega el sensor). */
    public BigDecimal redondear(double valor) {
        return BigDecimal.valueOf(valor).setScale(decimales, java.math.RoundingMode.HALF_UP);
    }

    public static VariableAmbiental porId(int id) {
        for (VariableAmbiental v : values()) {
            if (v.id == id) {
                return v;
            }
        }
        throw new IllegalArgumentException("No existe la variable con id " + id);
    }
}
