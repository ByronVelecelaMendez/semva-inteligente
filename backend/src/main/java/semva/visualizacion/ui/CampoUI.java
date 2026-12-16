package semva.visualizacion.ui;

import javax.swing.JComponent;
import javax.swing.border.AbstractBorder;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicPasswordFieldUI;
import javax.swing.plaf.basic.BasicTextFieldUI;
import javax.swing.text.JTextComponent;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;

/**
 * Campos de texto y de contraseña: fondo blanco, borde redondeado gris que se vuelve verde al escribir
 * (rojo si el campo tiene la propiedad "semva.error", amarillo si tiene "semva.aviso").
 */
public final class CampoUI {

    static final String ERROR = "semva.error";
    static final String AVISO = "semva.aviso";
    /** Campo sin fondo ni borde propios (va dentro de otro componente que los dibuja). */
    static final String PLANO = "semva.plano";

    private CampoUI() { }

    /** Texto normal. */
    public static class Texto extends BasicTextFieldUI {
        public static ComponentUI createUI(JComponent c) {
            return new Texto();
        }

        @Override
        protected void installDefaults() {
            super.installDefaults();
            preparar(getComponent());
        }

        @Override
        public void update(Graphics g, JComponent c) {
            fondo(g, c);
            paint(g, c);
        }
    }

    /** Contraseña. */
    public static class Clave extends BasicPasswordFieldUI {
        public static ComponentUI createUI(JComponent c) {
            return new Clave();
        }

        @Override
        protected void installDefaults() {
            super.installDefaults();
            preparar(getComponent());
        }

        @Override
        public void update(Graphics g, JComponent c) {
            fondo(g, c);
            paint(g, c);
        }
    }

    private static void preparar(JTextComponent c) {
        c.setOpaque(false);
        c.setBorder(new BordeCampo());
        c.setFont(Tema.fuente(java.awt.Font.PLAIN, 14f));
        c.setForeground(Tema.TEXTO);
        c.setCaretColor(Tema.VERDE);
        c.setSelectionColor(new Color(0xC8E6C9));
        c.setSelectedTextColor(Tema.TEXTO);
        c.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                c.repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                c.repaint();
            }
        });
    }

    private static void fondo(Graphics g0, JComponent c) {
        if (Boolean.TRUE.equals(c.getClientProperty(PLANO))) {
            return;
        }
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(c.isEnabled() ? Tema.BLANCO : Tema.FILA_ALTERNA);
        g.fillRoundRect(0, 0, c.getWidth() - 1, c.getHeight() - 1, Tema.RADIO, Tema.RADIO);
        g.dispose();
    }

    /** Borde redondeado cuyo color depende del estado del campo. */
    static final class BordeCampo extends AbstractBorder {
        @Override
        public void paintBorder(Component c, Graphics g0, int x, int y, int w, int h) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            JComponent jc = (JComponent) c;
            boolean error = Boolean.TRUE.equals(jc.getClientProperty(ERROR));
            boolean aviso = Boolean.TRUE.equals(jc.getClientProperty(AVISO));
            Color color = error ? Tema.ROJO : aviso ? new Color(0xF9A825)
                    : c.hasFocus() ? Tema.VERDE : Tema.BORDE;
            g.setColor(color);
            g.drawRoundRect(x, y, w - 1, h - 1, Tema.RADIO, Tema.RADIO);
            if (c.hasFocus() || error || aviso) {
                g.drawRoundRect(x + 1, y + 1, w - 3, h - 3, Tema.RADIO - 2, Tema.RADIO - 2);
            }
            g.dispose();
        }

        @Override
        public Insets getBorderInsets(Component c) {
            return new Insets(7, 12, 7, 12);
        }

        @Override
        public Insets getBorderInsets(Component c, Insets insets) {
            insets.set(7, 12, 7, 12);
            return insets;
        }
    }
}
