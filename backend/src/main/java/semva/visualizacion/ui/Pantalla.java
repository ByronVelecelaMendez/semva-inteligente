package semva.visualizacion.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;

/** Pantalla con titulo y boton para volver al menu principal. El contenido va en el centro. */
abstract class Pantalla extends JPanel {

    protected final VentanaPrincipal ventana;
    protected final JButton volver = new JButton("← Menú principal");

    Pantalla(VentanaPrincipal ventana, String titulo, String subtitulo) {
        this.ventana = ventana;
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 16, 8, 16));
        JPanel cabecera = new JPanel(new BorderLayout());
        JPanel textos = new JPanel(new BorderLayout());
        JLabel t = new JLabel(titulo);
        t.setFont(t.getFont().deriveFont(Font.BOLD, 20f));
        JLabel s = new JLabel(subtitulo);
        s.setForeground(new Color(0x666666));
        textos.add(t, BorderLayout.NORTH);
        textos.add(s, BorderLayout.SOUTH);
        volver.addActionListener(e -> ventana.mostrar(VentanaPrincipal.MENU));
        cabecera.add(textos, BorderLayout.CENTER);
        cabecera.add(volver, BorderLayout.EAST);
        add(cabecera, BorderLayout.NORTH);
    }

    /** Se llama cada vez que la pantalla aparece: aqui se recargan listas y datos. */
    abstract void alMostrar();
}
