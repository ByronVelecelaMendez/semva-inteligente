package semva.visualizacion.ui;

import semva.modelo.Usuario;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Barra superior común a todas las pantallas (blanca, con línea verde): logo y nombre a la izquierda; a la derecha, quién entró,
 * su rol y el botón "Cerrar sesión".
 */
class Encabezado extends JPanel {

    Encabezado(Usuario usuario, Runnable cerrarSesion) {
        super(new BorderLayout());
        setBackground(Tema.BLANCO);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 3, 0, Tema.VERDE),
                BorderFactory.createEmptyBorder(6, 24, 6, 24)));

        JPanel izquierda = new JPanel(new java.awt.GridBagLayout());
        izquierda.setOpaque(false);
        java.awt.GridBagConstraints c = new java.awt.GridBagConstraints();
        c.insets = new java.awt.Insets(0, 0, 0, 14);
        izquierda.add(new LogoVista(76, 0, false), c);
        JLabel nombre = new JLabel("SEMVA Inteligente");
        nombre.setFont(Tema.fuente(Font.BOLD, 20f));
        nombre.setForeground(Tema.VERDE);
        c.insets = new java.awt.Insets(0, 0, 0, 0);
        izquierda.add(nombre, c);

        JPanel derecha = new JPanel(new java.awt.GridBagLayout());
        derecha.setOpaque(false);
        JLabel persona = new JLabel(usuario.nombreCompleto());
        persona.setFont(Tema.fuente(Font.BOLD, 14f));
        persona.setForeground(Tema.TEXTO);
        java.awt.GridBagConstraints d = new java.awt.GridBagConstraints();
        d.insets = new java.awt.Insets(0, 6, 0, 6);
        derecha.add(persona, d);
        derecha.add(new Etiqueta(usuario.rol().nombre()), d);
        JButton salir = Tema.boton("Cerrar sesión", Tema.Estilo.SECUNDARIO);
        salir.setIcon(Iconos.de(Iconos.Tipo.SALIR, 18, Tema.AZUL));
        salir.addActionListener(e -> cerrarSesion.run());
        derecha.add(salir, d);

        add(izquierda, BorderLayout.WEST);
        add(derecha, BorderLayout.EAST);
    }

    /** Píldora con el rol ("Administrador"). */
    private static final class Etiqueta extends JLabel {
        Etiqueta(String texto) {
            super(texto);
            setFont(Tema.fuente(Font.BOLD, 12f));
            setForeground(Tema.VERDE);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(Tema.VERDE_FONDO);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
            g.setColor(Tema.HOJA);
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
            g.setFont(getFont());
            FontMetrics fm = g.getFontMetrics();
            g.setColor(getForeground());
            g.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2,
                    (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            g.dispose();
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(getFont());
            return new Dimension(fm.stringWidth(getText()) + 28, fm.getHeight() + 10);
        }
    }
}
