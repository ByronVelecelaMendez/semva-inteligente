package semva.visualizacion.ui;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import java.awt.BorderLayout;

/** Pantalla con título y subtítulo (la navegación está en la barra lateral). El contenido va en el centro. */
abstract class Pantalla extends JPanel {

    /** Botones de acción de la pantalla (arriba a la derecha, junto al título). */
    protected final JPanel acciones = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 8, 0));

    protected final VentanaPrincipal ventana;

    Pantalla(VentanaPrincipal ventana, String titulo, String subtitulo) {
        this.ventana = ventana;
        setLayout(new BorderLayout(0, 12));
        setBackground(Tema.FONDO);
        setBorder(BorderFactory.createEmptyBorder(16, 32, 12, 32));
        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.setOpaque(false);
        cabecera.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.BORDE),
                BorderFactory.createEmptyBorder(0, 0, 10, 0)));
        JPanel textos = new JPanel(new BorderLayout());
        textos.setOpaque(false);
        textos.add(Tema.titulo(titulo), BorderLayout.NORTH);
        textos.add(Tema.subtitulo(subtitulo), BorderLayout.SOUTH);
        acciones.setOpaque(false);
        JPanel centro = new JPanel(new java.awt.GridBagLayout());
        centro.setOpaque(false);
        centro.add(acciones);
        cabecera.add(textos, BorderLayout.CENTER);
        cabecera.add(centro, BorderLayout.EAST);
        add(cabecera, BorderLayout.NORTH);
    }

    /** Se llama cada vez que la pantalla aparece: aqui se recargan listas y datos. */
    abstract void alMostrar();
}
