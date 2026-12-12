package semva.modelo;

import java.math.BigDecimal;

/** Variable ambiental con su rango valido de medicion (tabla VARIABLE). */
public record Variable(int id, String nombre, String unidad, BigDecimal rangoMin, BigDecimal rangoMax) { }
