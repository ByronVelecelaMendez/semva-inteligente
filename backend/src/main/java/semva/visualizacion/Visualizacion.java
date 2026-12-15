package semva.visualizacion;

import semva.almacenamiento.BaseDatos;
import semva.almacenamiento.Conexion;
import semva.visualizacion.ui.VentanaPrincipal;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Programa principal del modulo de visualizacion: abre la ventana con el menu (registrar, umbral,
 * consultar, reporte, dashboard y salir).
 *
 * Ejecutar desde la carpeta backend/:  mvn compile exec:java "-Dexec.mainClass=semva.visualizacion.Visualizacion"
 */
public final class Visualizacion {

    private Visualizacion() { }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // si no se puede, se usa el aspecto por defecto de Java
        }
        Conexion conexion;
        try {
            conexion = Conexion.desdeConfiguracion();
            new BaseDatos(conexion).inicializar();
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(null,
                    "No se pudo conectar con la base de datos.\n"
                            + "Revise que PostgreSQL esté encendido y que backend/db.properties tenga la clave correcta.\n\n"
                            + "Detalle: " + e.getMessage(),
                    "SEMVA Inteligente", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
            return;
        }
        Conexion c = conexion;
        SwingUtilities.invokeLater(() ->
                new VentanaPrincipal(new ServicioVisualizacion(c), new RegistroLectura(c)).setVisible(true));
    }
}
