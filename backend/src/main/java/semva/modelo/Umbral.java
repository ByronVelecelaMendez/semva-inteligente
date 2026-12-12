package semva.modelo;

import java.math.BigDecimal;

/** Rango permitido de una variable; fuera de el se genera una alerta (tabla UMBRAL). */
public record Umbral(Integer id, int idVariable, BigDecimal minimo, BigDecimal maximo) { }
