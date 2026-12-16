package semva.visualizacion.ui;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.ComboPopup;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;

/** Lista desplegable moderna: fondo blanco, borde redondeado, flecha fina y lista con selección verde. */
public class ComboUI extends BasicComboBoxUI {

    public static ComponentUI createUI(JComponent c) {
        return new ComboUI();
    }

    @Override
    public void installUI(JComponent c) {
        super.installUI(c);
        c.setOpaque(false);
        c.setBackground(Tema.BLANCO);   // color propio (no del aspecto): el valor elegido se dibuja sobre blanco
        c.setBorder(BorderFactory.createEmptyBorder(1, 1, 1, 1));
        c.setFont(Tema.fuente(java.awt.Font.PLAIN, 13f));
        comboBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice,
                                                          boolean elegido, boolean foco) {
                javax.swing.JLabel l = (javax.swing.JLabel) super.getListCellRendererComponent(
                        lista, valor, indice, elegido, false);
                l.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
                l.setFont(Tema.fuente(java.awt.Font.PLAIN, 13f));
                l.setForeground(Tema.TEXTO);
                l.setBackground(indice >= 0 && elegido ? Tema.VERDE_FONDO : Tema.BLANCO);
                return l;
            }
        });
        comboBox.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                comboBox.repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                comboBox.repaint();
            }
        });
    }

    @Override
    protected JButton createArrowButton() {
        JButton b = new JButton(Iconos.de(Iconos.Tipo.FLECHA_ABAJO, 16, Tema.TEXTO_SUAVE));
        b.setBorder(BorderFactory.createEmptyBorder());
        b.setContentAreaFilled(false);
        b.setFocusable(false);
        b.putClientProperty(BotonUI.ESTILO, Tema.Estilo.ICONO);
        b.setPreferredSize(new Dimension(28, 28));
        return b;
    }

    @Override
    protected ComboPopup createPopup() {
        return new BasicComboPopup(comboBox) {
            @Override
            protected void configurePopup() {
                super.configurePopup();
                setBorder(BorderFactory.createLineBorder(Tema.BORDE));
            }

            @Override
            protected void configureList() {
                super.configureList();
                list.setSelectionBackground(Tema.VERDE_FONDO);
                list.setSelectionForeground(Tema.TEXTO);
                list.setBackground(Tema.BLANCO);
            }
        };
    }

    @Override
    public void paint(Graphics g0, JComponent c) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(comboBox.isEnabled() ? Tema.BLANCO : Tema.FILA_ALTERNA);
        g.fillRoundRect(0, 0, c.getWidth() - 1, c.getHeight() - 1, Tema.RADIO, Tema.RADIO);
        boolean foco = comboBox.hasFocus() || comboBox.isPopupVisible();
        g.setColor(foco ? Tema.VERDE : Tema.BORDE);
        g.drawRoundRect(0, 0, c.getWidth() - 1, c.getHeight() - 1, Tema.RADIO, Tema.RADIO);
        g.dispose();
        super.paint(g0, c);
    }

    @Override
    public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
        // el fondo ya lo dibuja paint()
    }

    @Override
    public void paintCurrentValue(Graphics g, Rectangle bounds, boolean hasFocus) {
        Rectangle r = new Rectangle(bounds.x + 4, bounds.y, bounds.width - 4, bounds.height);
        super.paintCurrentValue(g, r, false);
    }

    @Override
    protected Rectangle rectangleForCurrentValue() {
        Rectangle r = super.rectangleForCurrentValue();
        return r;
    }
}
