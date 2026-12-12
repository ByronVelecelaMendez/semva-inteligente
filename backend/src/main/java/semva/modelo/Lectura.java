package semva.modelo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Lectura ambiental (tabla LECTURA). Es el formato comun que intercambian
 * todos los modulos: nodo, variable, valor y fecha-hora. El id es null hasta
 * que la lectura se guarda.
 */
public record Lectura(Long id, int idNodo, int idVariable, BigDecimal valor, LocalDateTime fechaHora) {

    /** Crea una lectura nueva, todavia sin id. */
    public static Lectura nueva(int idNodo, int idVariable, BigDecimal valor, LocalDateTime fechaHora) {
        return new Lectura(null, idNodo, idVariable, valor, fechaHora);
    }
}
