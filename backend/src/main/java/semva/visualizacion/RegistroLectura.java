package semva.visualizacion;

import semva.alertas.ResultadoEvaluacion;
import semva.alertas.ServicioAlertas;
import semva.almacenamiento.AlertaRepositorio;
import semva.almacenamiento.Conexion;
import semva.almacenamiento.LecturaRepositorio;
import semva.almacenamiento.UmbralRepositorio;
import semva.almacenamiento.VariableRepositorio;
import semva.modelo.Lectura;
import semva.modelo.Nodo;
import semva.procesamiento.ProcesadorLecturas;
import semva.procesamiento.ProcesadorLecturas.ResultadoProcesamiento;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Opcion "Registrar lectura" del menu: recibe una lectura escrita a mano, comprueba que los campos
 * esten completos y que el nodo exista, y la entrega al modulo de procesamiento (ProcesadorLecturas),
 * que valida la variable y el rango (ALG-01), guarda (rechaza duplicados) y evalua la alerta.
 */
public class RegistroLectura {

    private final Conexion conexion;
    private final ProcesadorLecturas procesador;

    public RegistroLectura(Conexion conexion) {
        this.conexion = conexion;
        VariableRepositorio variables = new VariableRepositorio(conexion);
        // Notificador vacio: el resultado se muestra en la pantalla, no en la consola
        ServicioAlertas alertas = new ServicioAlertas(new UmbralRepositorio(conexion), variables,
                new AlertaRepositorio(conexion), resultado -> { });
        this.procesador = new ProcesadorLecturas(variables, new LecturaRepositorio(conexion), alertas);
    }

    public ResultadoRegistro registrar(Integer idNodo, Integer idVariable, BigDecimal valor, LocalDateTime fechaHora) {
        if (idNodo == null) {
            return ResultadoRegistro.invalida("Falta elegir el nodo");
        }
        if (idVariable == null) {
            return ResultadoRegistro.invalida("Falta elegir la variable");
        }
        if (valor == null) {
            return ResultadoRegistro.invalida("Falta escribir el valor");
        }
        if (fechaHora == null) {
            return ResultadoRegistro.invalida("Falta la fecha y hora");
        }
        boolean nodoExiste = false;
        for (Nodo n : ServicioVisualizacion.listarNodos(conexion)) {
            nodoExiste |= n.id() == idNodo;
        }
        if (!nodoExiste) {
            return ResultadoRegistro.invalida("No existe el nodo " + idNodo);
        }
        ResultadoProcesamiento r = procesador.procesar(Lectura.nueva(idNodo, idVariable, valor, fechaHora));
        return switch (r.estado()) {
            case PROCESADA -> {
                ResultadoEvaluacion evaluacion = r.resultadoAlerta().orElseThrow();
                yield new ResultadoRegistro(ResultadoRegistro.Estado.GUARDADA,
                        "Lectura guardada. " + evaluacion.mensaje(), evaluacion.alerta());
            }
            case DUPLICADA -> new ResultadoRegistro(ResultadoRegistro.Estado.DUPLICADA,
                    "Ya existe una lectura de ese nodo y esa variable en esa fecha y hora. No se guardo.", Optional.empty());
            case VARIABLE_INEXISTENTE -> ResultadoRegistro.invalida("No existe la variable " + idVariable);
            case FUERA_DE_RANGO -> ResultadoRegistro.invalida(r.detalle());
        };
    }
}
