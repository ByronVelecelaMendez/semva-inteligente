package semva.visualizacion;

import semva.modelo.Alerta;

import java.util.Optional;

/**
 * Resultado de registrar una lectura desde la pantalla.
 *
 * @param estado  GUARDADA, DUPLICADA (ya existia el mismo nodo, variable y fecha-hora) o INVALIDA
 * @param mensaje texto para mostrar al usuario
 * @param alerta  alerta generada, si la lectura quedo fuera del umbral
 */
public record ResultadoRegistro(Estado estado, String mensaje, Optional<Alerta> alerta) {

    public enum Estado { GUARDADA, DUPLICADA, INVALIDA }

    static ResultadoRegistro invalida(String mensaje) {
        return new ResultadoRegistro(Estado.INVALIDA, mensaje, Optional.empty());
    }

    public boolean guardada() {
        return estado == Estado.GUARDADA;
    }
}
