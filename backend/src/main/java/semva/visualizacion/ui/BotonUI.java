package semva.visualizacion.ui;

import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Aspecto de todos los botones: planos, con esquinas redondeadas. El estilo se elige con
 * {@link Tema#primario}, {@link Tema#secundario}, etc.; los botones de los cuadros de diálogo usan el
 * estilo secundario y el botón por defecto usa el primario.
 */
public class BotonUI extends BasicButtonUI {

    static final String ESTILO = "semva.estilo";

    public static ComponentUI createUI(JComponent c) {
        return new BotonUI();
    }

    @Override
    protected void installDefaults(AbstractButton b) {
        super.installDefaults(b);
        b.setOpaque(false);
        b.setRolloverEnabled(true);
        b.setFocusPainted(false);
        b.setFont(Tema.fuente(Font.BOLD, 13f));
        b.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        b.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
    }

    @Override
    public void paint(Graphics g0, JComponent c) {
        AbstractButton b = (AbstractButton) c;
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Tema.Estilo estilo = estiloDe(b);
        boolean activo = b.isEnabled();
        boolean encima = activo && (b.getModel().isRollover() || b.getModel().isPressed());
        Color relleno;
        Color letra;
        Color borde = null;
        switch (estilo) {
            case PRIMARIO -> {
                relleno = !activo ? new Color(0xB9C9BD) : encima ? Tema.VERDE_CLARO : Tema.VERDE;
                letra = Tema.BLANCO;
            }
            case TRANSPARENTE -> {
                relleno = encima ? new Color(255, 255, 255, 55) : new Color(255, 255, 255, 28);
                letra = Tema.BLANCO;
            }
            case ICONO -> {
                relleno = encima ? new Color(0, 0, 0, 14) : new Color(0, 0, 0, 0);
                letra = Boolean.TRUE.equals(b.getClientProperty("semva.enlace")) ? Tema.AZUL : Tema.TEXTO_SUAVE;
            }
            default -> {
                relleno = encima ? Tema.FILA_ALTERNA : Tema.BLANCO;
                letra = activo ? Tema.AZUL : new Color(0x94A3B8);
                borde = Tema.BORDE;
            }
        }
        int w = b.getWidth();
        int h = b.getHeight();
        g.setColor(relleno);
        g.fillRoundRect(0, 0, w - 1, h - 1, Tema.RADIO, Tema.RADIO);
        if (borde != null) {
            g.setColor(borde);
            g.drawRoundRect(0, 0, w - 1, h - 1, Tema.RADIO, Tema.RADIO);
        }
        Icon icono = b.getIcon();
        String texto = b.getText() == null ? "" : b.getText();
        g.setFont(b.getFont());
        FontMetrics fm = g.getFontMetrics();
        int anchoTexto = fm.stringWidth(texto);
        int anchoIcono = icono == null ? 0 : icono.getIconWidth();
        int hueco = icono != null && !texto.isEmpty() ? 8 : 0;
        int x = (w - (anchoIcono + hueco + anchoTexto)) / 2;
        if (icono != null) {
            icono.paintIcon(b, g, x, (h - icono.getIconHeight()) / 2);
            x += anchoIcono + hueco;
        }
        g.setColor(letra);
        g.drawString(texto, x, (h - fm.getHeight()) / 2 + fm.getAscent());
        g.dispose();
    }

    @Override
    public Dimension getPreferredSize(JComponent c) {
        AbstractButton b = (AbstractButton) c;
        FontMetrics fm = b.getFontMetrics(b.getFont());
        String texto = b.getText() == null ? "" : b.getText();
        Icon icono = b.getIcon();
        int ancho = fm.stringWidth(texto) + (icono == null ? 0 : icono.getIconWidth()
                + (texto.isEmpty() ? 0 : 8));
        int alto = Math.max(fm.getHeight(), icono == null ? 0 : icono.getIconHeight());
        java.awt.Insets in = b.getInsets();
        return new Dimension(ancho + in.left + in.right, Math.max(34, alto + in.top + in.bottom));
    }

    private static Tema.Estilo estiloDe(AbstractButton b) {
        Object e = b.getClientProperty(ESTILO);
        if (e instanceof Tema.Estilo estilo) {
            return estilo;
        }
        if (b instanceof JButton jb && jb.getRootPane() != null && jb.getRootPane().getDefaultButton() == jb) {
            return Tema.Estilo.PRIMARIO;
        }
        return Tema.Estilo.SECUNDARIO;
    }
}
