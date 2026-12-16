package semva.visualizacion.ui;

import javax.swing.JOptionPane;
import javax.swing.SwingWorker;
import java.awt.Component;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Ejecuta consultas a la base de datos fuera del hilo de la ventana para que no se congele. */
final class Tareas {

    private Tareas() { }

    static <T> void ejecutar(Component padre, Supplier<T> trabajo, Consumer<T> alTerminar) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() {
                return trabajo.get();
            }

            @Override
            protected void done() {
                try {
                    alTerminar.accept(get());
                } catch (java.util.concurrent.ExecutionException e) {
                    error(padre, e.getCause() == null ? e : e.getCause());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    static void error(Component padre, Throwable e) {
        String mensaje = e.getMessage() == null ? e.toString() : e.getMessage();
        JOptionPane.showMessageDialog(padre, mensaje, "No se pudo completar", JOptionPane.ERROR_MESSAGE);
    }

    static void aviso(Component padre, String mensaje) {
        JOptionPane.showMessageDialog(padre, mensaje, "Aviso", JOptionPane.INFORMATION_MESSAGE);
    }
}
