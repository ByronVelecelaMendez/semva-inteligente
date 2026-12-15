package semva.alertas;

import semva.almacenamiento.AlertaRepositorio;
import semva.almacenamiento.Conexion;
import semva.almacenamiento.UmbralRepositorio;
import semva.almacenamiento.VariableRepositorio;
import semva.modelo.Alerta;
import semva.modelo.Lectura;
import semva.modelo.Umbral;
import semva.modelo.Variable;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

/**
 * Modulo de alertas: aplica ALG-02 a cada lectura guardada.
 * <ol>
 *   <li>Obtiene el umbral de la variable (UMBRAL).</li>
 *   <li>Compara el valor y decide si hay alerta (EvaluadorAlertas).</li>
 *   <li>Si la hay, la guarda con su tipo BAJA o ALTA y su mensaje (ALERTA).</li>
 *   <li>Muestra el resultado al usuario (NotificadorAlertas).</li>
 * </ol>
 * Tambien cuenta las alertas por variable para el grafico circular RD-03 y mide
 * el tiempo de respuesta desde que llega la lectura hasta que se muestra la alerta.
 */
public class ServicioAlertas {

    private final UmbralRepositorio umbrales;
    private final VariableRepositorio variables;
    private final AlertaRepositorio alertas;
    private final NotificadorAlertas notificador;
    private final EvaluadorAlertas evaluador = new EvaluadorAlertas();

    private long ultimoTiempoRespuestaNanos;

    public ServicioAlertas(UmbralRepositorio umbrales, VariableRepositorio variables,
                           AlertaRepositorio alertas, NotificadorAlertas notificador) {
        this.umbrales = umbrales;
        this.variables = variables;
        this.alertas = alertas;
        this.notificador = notificador;
    }

    /** Servicio con los repositorios de PostgreSQL y salida por consola. */
    public static ServicioAlertas conBaseDeDatos(Conexion conexion) {
        return new ServicioAlertas(new UmbralRepositorio(conexion), new VariableRepositorio(conexion),
                new AlertaRepositorio(conexion), NotificadorAlertas.consola());
    }

    /**
     * Evalua una lectura ya guardada (con id), guarda la alerta si corresponde y la muestra.
     *
     * @return el resultado; si hubo alerta, la alerta devuelta ya tiene su id de la base
     */
    public ResultadoEvaluacion procesar(Lectura lectura) {
        long inicio = System.nanoTime();
        Optional<Umbral> umbral = umbrales.obtener(lectura.idVariable());
        Variable variable = variables.obtener(lectura.idVariable()).orElse(null);
        ResultadoEvaluacion resultado = evaluador.evaluar(lectura, umbral, variable);
        if (resultado.hayAlerta()) {
            Alerta guardada = alertas.guardar(resultado.alerta().get());
            resultado = new ResultadoEvaluacion(lectura, resultado.estado(), resultado.mensaje(), Optional.of(guardada));
        }
        notificador.notificar(resultado);
        ultimoTiempoRespuestaNanos = System.nanoTime() - inicio;
        return resultado;
    }

    /** Cantidad de alertas por variable en el periodo, para el grafico circular RD-03. */
    public Map<String, Long> contarPorVariable(LocalDateTime inicio, LocalDateTime fin) {
        return alertas.contarPorVariable(inicio, fin);
    }

    /** Tiempo de la ultima llamada a procesar, en milisegundos (medicion del plan de pruebas). */
    public double ultimoTiempoRespuestaMs() {
        return ultimoTiempoRespuestaNanos / 1_000_000.0;
    }
}
