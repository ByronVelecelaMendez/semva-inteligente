package semva.procesamiento;

import semva.adquisicion.DestinoLecturas;
import semva.alertas.ResultadoEvaluacion;
import semva.alertas.ServicioAlertas;
import semva.almacenamiento.Conexion;
import semva.almacenamiento.LecturaRepositorio;
import semva.almacenamiento.VariableRepositorio;
import semva.modelo.Lectura;
import semva.modelo.Variable;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Modulo de procesamiento (ALG-01): recibe cada lectura desde adquisicion,
 * valida que la variable exista y que el valor este dentro del rango permitido,
 * la persiste y delega la evaluacion de alertas al modulo de alertas.
 */
public class ProcesadorLecturas implements DestinoLecturas {

    public enum EstadoProcesamiento {
        PROCESADA,
        VARIABLE_INEXISTENTE,
        FUERA_DE_RANGO,
        DUPLICADA
    }

    public record ResultadoProcesamiento(
            EstadoProcesamiento estado,
            String detalle,
            Optional<Lectura> lecturaGuardada,
            Optional<ResultadoEvaluacion> resultadoAlerta
    ) {
        public boolean fueAceptada() {
            return estado == EstadoProcesamiento.PROCESADA;
        }
    }

    private final VariableRepositorio variableRepositorio;
    private final LecturaRepositorio lecturaRepositorio;
    private final ServicioAlertas servicioAlertas;

    public ProcesadorLecturas(VariableRepositorio variableRepositorio,
                              LecturaRepositorio lecturaRepositorio,
                              ServicioAlertas servicioAlertas) {
        this.variableRepositorio = variableRepositorio;
        this.lecturaRepositorio = lecturaRepositorio;
        this.servicioAlertas = servicioAlertas;
    }

    /** Crea el procesador conectado a PostgreSQL y al servicio de alertas por defecto. */
    public static ProcesadorLecturas conBaseDeDatos(Conexion conexion) {
        return new ProcesadorLecturas(
                new VariableRepositorio(conexion),
                new LecturaRepositorio(conexion),
                ServicioAlertas.conBaseDeDatos(conexion)
        );
    }

    @Override
    public void recibir(Lectura lectura) {
        procesar(lectura);
    }

    /**
     * Valida, almacena y evalua alertas para una lectura entrante.
     */
    public ResultadoProcesamiento procesar(Lectura lectura) {
        if (lectura == null || lectura.valor() == null || lectura.fechaHora() == null) {
            throw new IllegalArgumentException("La lectura, su valor y su fecha-hora son obligatorios");
        }

        // 1. Verificar que la variable exista
        Optional<Variable> variableOpt = variableRepositorio.obtener(lectura.idVariable());
        if (variableOpt.isEmpty()) {
            return new ResultadoProcesamiento(
                    EstadoProcesamiento.VARIABLE_INEXISTENTE,
                    "Variable no encontrada con id=" + lectura.idVariable(),
                    Optional.empty(),
                    Optional.empty()
            );
        }

        // 2. Validar que el valor este dentro de [rangoMin, rangoMax]
        Variable variable = variableOpt.get();
        if (!estaEnRango(lectura.valor(), variable)) {
            return new ResultadoProcesamiento(
                    EstadoProcesamiento.FUERA_DE_RANGO,
                    String.format("Valor %s fuera de rango [%s, %s] para %s",
                            lectura.valor(), variable.rangoMin(), variable.rangoMax(), variable.nombre()),
                    Optional.empty(),
                    Optional.empty()
            );
        }

        // 3. Guardar la lectura valida
        Optional<Lectura> guardadaOpt = lecturaRepositorio.guardar(lectura);
        if (guardadaOpt.isEmpty()) {
            return new ResultadoProcesamiento(
                    EstadoProcesamiento.DUPLICADA,
                    "Lectura duplicada para nodo=" + lectura.idNodo()
                            + ", variable=" + lectura.idVariable()
                            + ", fecha=" + lectura.fechaHora(),
                    Optional.empty(),
                    Optional.empty()
            );
        }

        // 4. Llamar a ServicioAlertas con la lectura ya guardada (con id)
        Lectura lecturaGuardada = guardadaOpt.get();
        ResultadoEvaluacion evaluacion = servicioAlertas.procesar(lecturaGuardada);

        return new ResultadoProcesamiento(
                EstadoProcesamiento.PROCESADA,
                "Lectura procesada correctamente con id=" + lecturaGuardada.id(),
                Optional.of(lecturaGuardada),
                Optional.ofNullable(evaluacion)
        );
    }

    private boolean estaEnRango(BigDecimal valor, Variable variable) {
        if (variable.rangoMin() != null && valor.compareTo(variable.rangoMin()) < 0) {
            return false;
        }
        if (variable.rangoMax() != null && valor.compareTo(variable.rangoMax()) > 0) {
            return false;
        }
        return true;
    }
}