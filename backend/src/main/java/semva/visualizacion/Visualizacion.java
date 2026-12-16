package semva.visualizacion;

import semva.almacenamiento.BaseDatos;
import semva.almacenamiento.Conexion;
import semva.almacenamiento.UsuarioRepositorio;
import semva.visualizacion.ui.Tema;
import semva.visualizacion.ui.VentanaLogin;
import semva.visualizacion.ui.VentanaPrincipal;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 * Programa principal del modulo de visualizacion: abre la ventana con el menu (registrar, umbral,
 * consultar, reporte, dashboard y salir).
 *
 * Ejecutar desde la carpeta backend/:  mvn compile exec:java "-Dexec.mainClass=semva.visualizacion.Visualizacion"
 */
public final class Visualizacion {

    private Visualizacion() { }

    public static void main(String[] args) {
        Tema.instalar();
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
        SwingUtilities.invokeLater(() -> iniciarSesion(c));
    }

    /** Muestra el inicio de sesión; al entrar abre la ventana principal, y al cerrar sesión vuelve aquí. */
    private static void iniciarSesion(Conexion c) {
        new VentanaLogin(new UsuarioRepositorio(c), usuario ->
                new VentanaPrincipal(new ServicioVisualizacion(c), new RegistroLectura(c), usuario,
                        () -> iniciarSesion(c)).setVisible(true)).setVisible(true);
    }
}
