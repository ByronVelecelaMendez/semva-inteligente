package semva.visualizacion.ui;

import javax.swing.JButton;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;

/** Menu principal con las opciones del Manual: registrar, umbral, consultar, reporte, dashboard y salir. */
class PanelInicio extends Pantalla {

    PanelInicio(VentanaPrincipal ventana) {
        super(ventana, "SEMVA Inteligente", "Sistema de monitoreo y visualización ambiental · Menú principal");
        JPanel rejilla = new JPanel(new GridLayout(2, 3, 16, 16));
        rejilla.add(boton("Registrar lectura", "Guardar una lectura manual", () -> ventana.mostrar(VentanaPrincipal.REGISTRAR)));
        rejilla.add(boton("Configurar umbral", "Mínimo y máximo de cada variable", () -> ventana.mostrar(VentanaPrincipal.UMBRAL)));
        rejilla.add(boton("Consultar lecturas", "Pantalla C-01", () -> ventana.mostrar(VentanaPrincipal.CONSULTA)));
        rejilla.add(boton("Reporte", "Reporte R-01", () -> ventana.mostrar(VentanaPrincipal.REPORTE)));
        rejilla.add(boton("Dashboard", "Gráficos RD-01 a RD-05", () -> ventana.mostrar(VentanaPrincipal.DASHBOARD)));
        rejilla.add(boton("Salir", "Cerrar la aplicación", ventana::salir));
        JPanel centrado = new JPanel(new java.awt.GridBagLayout());
        centrado.add(rejilla);
        add(centrado, BorderLayout.CENTER);
        volver.setVisible(false);
    }

    private static JButton boton(String titulo, String detalle, Runnable accion) {
        JButton b = new JButton("<html><div style='text-align:center'><b style='font-size:15px'>" + titulo
                + "</b><br><span style='color:#666666'>" + detalle + "</span></div></html>");
        b.setPreferredSize(new Dimension(260, 120));
        b.setFocusPainted(false);
        b.addActionListener(e -> accion.run());
        return b;
    }

    @Override
    void alMostrar() {
        // el menu no necesita recargar nada
    }
}
