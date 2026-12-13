package semva.alertas;

/** Forma de mostrar la alerta al usuario. Hoy es la consola; luego puede ser la ventana de visualizacion. */
@FunctionalInterface
public interface NotificadorAlertas {

    void notificar(ResultadoEvaluacion resultado);

    /** Muestra el resultado por consola, como el prototipo 1.0. */
    static NotificadorAlertas consola() {
        return r -> System.out.println((r.hayAlerta() ? "[ALERTA " + r.estado() + "] " : "[OK] ") + r.mensaje());
    }
}
