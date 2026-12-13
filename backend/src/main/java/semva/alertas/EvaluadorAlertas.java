package semva.alertas;

import semva.modelo.Alerta;
import semva.modelo.Lectura;
import semva.modelo.Umbral;
import semva.modelo.Variable;

import java.util.Objects;
import java.util.Optional;

/**
 * ALG-02: compara el valor de una lectura con el umbral de su variable y decide si hay alerta.
 * <ul>
 *   <li>valor &lt; minimo  -&gt; alerta BAJA</li>
 *   <li>valor &gt; maximo  -&gt; alerta ALTA</li>
 *   <li>minimo &lt;= valor &lt;= maximo -&gt; sin alerta (NORMAL)</li>
 *   <li>la variable no tiene umbral -&gt; sin alerta (SIN_UMBRAL)</li>
 * </ul>
 * Esta clase no usa la base de datos, asi que se prueba sola con datos simulados.
 */
public class EvaluadorAlertas {

    /** Largo maximo de la columna alerta.mensaje en schema.sql. */
    static final int LARGO_MAXIMO_MENSAJE = 200;

    /**
     * Evalua la lectura. Para generar la alerta la lectura debe estar guardada (tener id),
     * porque la tabla ALERTA apunta a la lectura que la origino.
     *
     * @param lectura  lectura ya guardada
     * @param umbral   umbral de la variable, vacio si no esta configurado
     * @param variable datos de la variable (nombre y unidad) para el mensaje; puede ser null
     */
    public ResultadoEvaluacion evaluar(Lectura lectura, Optional<Umbral> umbral, Variable variable) {
        Objects.requireNonNull(lectura, "La lectura es obligatoria");
        Objects.requireNonNull(lectura.valor(), "La lectura no tiene valor");
        String nombre = nombreVariable(lectura, variable);
        String unidad = variable != null && variable.unidad() != null ? " " + variable.unidad() : "";
        String valor = lectura.valor().stripTrailingZeros().toPlainString() + unidad;

        if (umbral == null || umbral.isEmpty()) {
            return new ResultadoEvaluacion(lectura, ResultadoEvaluacion.Estado.SIN_UMBRAL,
                    nombre + " sin umbral configurado: " + valor + " (no se evalua alerta)", Optional.empty());
        }
        Umbral u = umbral.get();
        if (u.idVariable() != lectura.idVariable()) {
            throw new IllegalArgumentException("El umbral es de la variable " + u.idVariable()
                    + " y la lectura de la variable " + lectura.idVariable());
        }

        TipoAlerta tipo;
        String mensaje;
        if (lectura.valor().compareTo(u.minimo()) < 0) {
            tipo = TipoAlerta.BAJA;
            mensaje = nombre + " baja: " + valor + " en nodo " + lectura.idNodo()
                    + " (minimo " + u.minimo().stripTrailingZeros().toPlainString() + unidad + ")";
        } else if (lectura.valor().compareTo(u.maximo()) > 0) {
            tipo = TipoAlerta.ALTA;
            mensaje = nombre + " alta: " + valor + " en nodo " + lectura.idNodo()
                    + " (maximo " + u.maximo().stripTrailingZeros().toPlainString() + unidad + ")";
        } else {
            return new ResultadoEvaluacion(lectura, ResultadoEvaluacion.Estado.NORMAL,
                    nombre + " dentro del rango normal: " + valor, Optional.empty());
        }

        if (lectura.id() == null) {
            throw new IllegalArgumentException("La lectura debe estar guardada (con id) antes de generar su alerta");
        }
        mensaje = recortar(mensaje);
        Alerta alerta = new Alerta(null, lectura.id(), tipo.name(), mensaje, lectura.fechaHora());
        return new ResultadoEvaluacion(lectura, ResultadoEvaluacion.Estado.valueOf(tipo.name()), mensaje,
                Optional.of(alerta));
    }

    private static String nombreVariable(Lectura lectura, Variable variable) {
        if (variable != null && variable.nombre() != null && !variable.nombre().isBlank()) {
            return variable.nombre();
        }
        return "Variable " + lectura.idVariable();
    }

    private static String recortar(String mensaje) {
        return mensaje.length() <= LARGO_MAXIMO_MENSAJE ? mensaje : mensaje.substring(0, LARGO_MAXIMO_MENSAJE);
    }
}
