package semva.visualizacion.ui;

import semva.modelo.Rol;
import semva.modelo.Usuario;
import semva.visualizacion.RegistroLectura;
import semva.visualizacion.ServicioVisualizacion;

import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.util.LinkedHashMap;
import java.util.Map;

/** Ventana unica de la aplicacion: menu superior, una pantalla a la vez y barra de estado. */
public class VentanaPrincipal extends JFrame {

    static final String MENU = "menu";
    static final String REGISTRAR = "registrar";
    static final String UMBRAL = "umbral";
    static final String CONSULTA = "consulta";
    static final String REPORTE = "reporte";
    static final String DASHBOARD = "dashboard";

    private final CardLayout cartas = new CardLayout();
    private final JPanel contenido = new JPanel(cartas);
    private final JLabel estado = new JLabel(" ");
    private final Map<String, Pantalla> pantallas = new LinkedHashMap<>();
    private final BarraLateral barra;
    private final Usuario usuario;
    private final Runnable alCerrarSesion;

    public VentanaPrincipal(ServicioVisualizacion servicio, RegistroLectura registro, Usuario usuario,
                            Runnable alCerrarSesion) {
        super("SEMVA Inteligente");
        this.usuario = usuario;
        this.alCerrarSesion = alCerrarSesion;
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                salir();
            }
        });
        pantallas.put(MENU, new PanelInicio(this, servicio, usuario));
        pantallas.put(REGISTRAR, new PanelRegistrar(this, servicio, registro));
        pantallas.put(UMBRAL, new PanelUmbral(this, servicio));
        pantallas.put(CONSULTA, new PanelConsulta(this, servicio));
        pantallas.put(REPORTE, new PanelReporte(this, servicio));
        pantallas.put(DASHBOARD, new PanelDashboard(this, servicio));
        pantallas.forEach((nombre, p) -> contenido.add(p, nombre));

        contenido.setBackground(Tema.FONDO);
        barra = new BarraLateral(usuario.rol(), this::mostrar);
        add(new Encabezado(usuario, this::cerrarSesion), BorderLayout.NORTH);
        add(barra, BorderLayout.WEST);
        add(contenido, BorderLayout.CENTER);
        setIconImages(Tema.iconosVentana());
        setMinimumSize(new Dimension(1280, 680));
        setSize(1240, 820);
        setLocationRelativeTo(null);
        mostrar(MENU);
    }

    void mostrar(String nombre) {
        Rol rol = usuario.rol();
        if ((REGISTRAR.equals(nombre) && !rol.puedeRegistrarLecturas())
                || (UMBRAL.equals(nombre) && !rol.puedeConfigurarUmbrales())) {
            JOptionPane.showMessageDialog(this, "Tu rol (" + rol.nombre() + ") no tiene permiso para esta opción.",
                    "Sin permiso", JOptionPane.WARNING_MESSAGE);
            return;
        }
        estado(" ");
        barra.seleccionar(nombre);
        Pantalla p = pantallas.get(nombre);
        cartas.show(contenido, nombre);
        try {
            p.alMostrar();
        } catch (RuntimeException e) {
            Tareas.error(this, e);
        }
    }

    /** Texto de la barra de estado (por ejemplo "120 lecturas en 35 ms"). */
    void estado(String texto) {
        estado.setText(texto);
    }

    void cerrarSesion() {
        int r = JOptionPane.showConfirmDialog(this, "¿Desea cerrar la sesión de " + usuario.nombreUsuario() + "?",
                "Cerrar sesión", JOptionPane.YES_NO_OPTION);
        if (r == JOptionPane.YES_OPTION) {
            dispose();
            alCerrarSesion.run();
        }
    }

    void salir() {
        int r = JOptionPane.showConfirmDialog(this, "¿Desea salir de la aplicación?", "Salir",
                JOptionPane.YES_NO_OPTION);
        if (r == JOptionPane.YES_OPTION) {
            dispose();
            System.exit(0);
        }
    }
}
