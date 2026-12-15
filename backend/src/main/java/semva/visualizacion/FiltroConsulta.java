package semva.visualizacion;

import java.time.LocalDateTime;

/**
 * Filtros de una consulta: periodo (obligatorio), variable y nodo (opcionales; null = todos).
 * Las dos fechas son obligatorias y "desde" no puede ser posterior a "hasta".
 */
public record FiltroConsulta(LocalDateTime desde, LocalDateTime hasta, Integer idVariable, Integer idNodo) {

    public FiltroConsulta {
        if (desde == null || hasta == null) {
            throw new IllegalArgumentException("Falta el periodo: escriba la fecha 'desde' y la fecha 'hasta'");
        }
        if (desde.isAfter(hasta)) {
            throw new IllegalArgumentException("La fecha 'desde' debe ser anterior o igual a la fecha 'hasta'");
        }
    }
}
