package semva.alertas;

import semva.modelo.Alerta;
import semva.modelo.Lectura;

import java.util.Optional;

/**
 * Resultado de evaluar una lectura con ALG-02.
 *
 * @param lectura lectura evaluada (formato comun: nodo, variable, valor, fecha-hora)
 * @param estado  NORMAL, BAJA, ALTA o SIN_UMBRAL
 * @param mensaje texto para mostrar al usuario
 * @param alerta  alerta generada (solo si el estado es BAJA o ALTA)
 */
public record ResultadoEvaluacion(Lectura lectura, Estado estado, String mensaje, Optional<Alerta> alerta) {

    /** Estado de la lectura frente a su umbral. */
    public enum Estado { NORMAL, BAJA, ALTA, SIN_UMBRAL }

    public boolean hayAlerta() {
        return alerta.isPresent();
    }
}
