package semva.procesamiento;

import semva.adquisicion.DestinoLecturas;
import semva.almacenamiento.Conexion;
import semva.modelo.Lectura;
import semva.procesamiento.ProcesadorLecturas.ResultadoProcesamiento;

/**
 * Destino de adquisicion que entrega cada lectura al modulo de procesamiento
 * (validar, guardar y evaluar alertas) y lleva la cuenta de lo que paso con ellas.
 * Las lecturas rechazadas se informan por consola con su motivo.
 */
public class DestinoProcesamiento implements DestinoLecturas {

    private final ProcesadorLecturas procesador;
    private long procesadas;
    private long rechazadas;

    public DestinoProcesamiento(ProcesadorLecturas procesador) {
        this.procesador = procesador;
    }

    /** Procesador conectado a PostgreSQL, con las alertas mostradas por consola. */
    public static DestinoProcesamiento conBaseDeDatos(Conexion conexion) {
        return new DestinoProcesamiento(ProcesadorLecturas.conBaseDeDatos(conexion));
    }

    @Override
    public synchronized void recibir(Lectura lectura) {
        ResultadoProcesamiento r = procesador.procesar(lectura);
        if (r.fueAceptada()) {
            procesadas++;
        } else {
            rechazadas++;
            System.out.println("[Procesamiento] Lectura rechazada (" + r.estado() + "): " + r.detalle());
        }
    }

    public synchronized long procesadas() { return procesadas; }
    public synchronized long rechazadas() { return rechazadas; }
}
