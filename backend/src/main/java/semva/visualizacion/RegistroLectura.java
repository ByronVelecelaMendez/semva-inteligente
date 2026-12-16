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
import semva.modelo.Variable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Opcion "Registrar lectura" del menu: recibe una lectura escrita a mano y recorre el camino del
 * sistema: valida (campos completos, nodo y variable existentes, valor en el rango de la variable),
 * guarda (rechaza duplicados) y evalua la alerta con ServicioAlertas.
 *
 * PROVISIONAL: la validacion (ALG-01) es del modulo de procesamiento. Cuando este lista, esta clase
 * se reemplaza por una llamada a su implementacion de DestinoLecturas, y la pantalla no cambia.
 */
public class RegistroLectura {

    private final Conexion conexion;
    private final LecturaRepositorio lecturas;
    private final VariableRepositorio variables;
    private final ServicioAlertas alertas;

    public RegistroLectura(Conexion conexion) {
        this.conexion = conexion;
        this.lecturas = new LecturaRepositorio(conexion);
        this.variables = new VariableRepositorio(conexion);
        // Notificador vacio: el resultado se muestra en la pantalla, no en la consola
        this.alertas = new ServicioAlertas(new UmbralRepositorio(conexion), variables,
                new AlertaRepositorio(conexion), resultado -> { });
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
        Optional<Variable> variable = variables.obtener(idVariable);
        if (variable.isEmpty()) {
            return ResultadoRegistro.invalida("No existe la variable " + idVariable);
        }
        Variable v = variable.get();
        if (valor.compareTo(v.rangoMin()) < 0 || valor.compareTo(v.rangoMax()) > 0) {
            return ResultadoRegistro.invalida("El valor " + valor.stripTrailingZeros().toPlainString()
                    + " esta fuera del rango de " + v.nombre() + " (" + v.rangoMin().stripTrailingZeros().toPlainString()
                    + " a " + v.rangoMax().stripTrailingZeros().toPlainString() + " " + v.unidad() + ")");
        }
        Optional<Lectura> guardada = lecturas.guardar(Lectura.nueva(idNodo, idVariable, valor, fechaHora));
        if (guardada.isEmpty()) {
            return new ResultadoRegistro(ResultadoRegistro.Estado.DUPLICADA,
                    "Ya existe una lectura de ese nodo y esa variable en esa fecha y hora. No se guardo.", Optional.empty());
        }
        ResultadoEvaluacion evaluacion = alertas.procesar(guardada.get());
        return new ResultadoRegistro(ResultadoRegistro.Estado.GUARDADA,
                "Lectura guardada. " + evaluacion.mensaje(), evaluacion.alerta());
    }
}
