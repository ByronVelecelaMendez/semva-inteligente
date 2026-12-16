package semva.visualizacion.ui;

import semva.visualizacion.RegistroLectura;
import semva.visualizacion.ServicioVisualizacion;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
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

    public VentanaPrincipal(ServicioVisualizacion servicio, RegistroLectura registro) {
        super("SEMVA Inteligente · Visualización");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                salir();
            }
        });
        pantallas.put(MENU, new PanelInicio(this));
        pantallas.put(REGISTRAR, new PanelRegistrar(this, servicio, registro));
        pantallas.put(UMBRAL, new PanelUmbral(this, servicio));
        pantallas.put(CONSULTA, new PanelConsulta(this, servicio));
        pantallas.put(REPORTE, new PanelReporte(this, servicio));
        pantallas.put(DASHBOARD, new PanelDashboard(this, servicio));
        pantallas.forEach((nombre, p) -> contenido.add(p, nombre));

        setJMenuBar(crearMenu());
        estado.setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 12));
        estado.setForeground(new Color(0x666666));
        add(contenido, BorderLayout.CENTER);
        add(estado, BorderLayout.SOUTH);
        setMinimumSize(new Dimension(1000, 680));
        setSize(1240, 820);
        setLocationRelativeTo(null);
        mostrar(MENU);
    }

    private JMenuBar crearMenu() {
        JMenuBar barra = new JMenuBar();
        JMenu archivo = new JMenu("Archivo");
        archivo.add(item("Menú principal", () -> mostrar(MENU)));
        archivo.addSeparator();
        archivo.add(item("Salir", this::salir));
        JMenu datos = new JMenu("Datos");
        datos.add(item("Registrar lectura", () -> mostrar(REGISTRAR)));
        datos.add(item("Configurar umbral", () -> mostrar(UMBRAL)));
        JMenu ver = new JMenu("Consultas");
        ver.add(item("Consultar lecturas (C-01)", () -> mostrar(CONSULTA)));
        ver.add(item("Reporte (R-01)", () -> mostrar(REPORTE)));
        ver.add(item("Dashboard (RD-01 a RD-05)", () -> mostrar(DASHBOARD)));
        JMenu ayuda = new JMenu("Ayuda");
        ayuda.add(item("Acerca de", () -> JOptionPane.showMessageDialog(this,
                "SEMVA Inteligente · Grupo 4\nMódulo de visualización\nArquitectura y Organización de Computadores",
                "Acerca de", JOptionPane.INFORMATION_MESSAGE)));
        barra.add(archivo);
        barra.add(datos);
        barra.add(ver);
        barra.add(ayuda);
        return barra;
    }

    private static JMenuItem item(String texto, Runnable accion) {
        JMenuItem i = new JMenuItem(texto);
        i.addActionListener(e -> accion.run());
        return i;
    }

    void mostrar(String nombre) {
        estado(" ");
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

    void salir() {
        int r = JOptionPane.showConfirmDialog(this, "¿Desea salir de la aplicación?", "Salir",
                JOptionPane.YES_NO_OPTION);
        if (r == JOptionPane.YES_OPTION) {
            dispose();
            System.exit(0);
        }
    }
}
