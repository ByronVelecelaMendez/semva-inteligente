package semva.visualizacion.ui;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;

/** Barra de desplazamiento delgada y redondeada, sin flechas. */
public class BarraUI extends BasicScrollBarUI {

    public static ComponentUI createUI(JComponent c) {
        return new BarraUI();
    }

    @Override
    public void installUI(JComponent c) {
        super.installUI(c);
        c.setOpaque(false);
        c.setPreferredSize(c instanceof javax.swing.JScrollBar b && b.getOrientation() == javax.swing.JScrollBar.HORIZONTAL
                ? new Dimension(100, 12) : new Dimension(12, 100));
    }

    @Override
    protected JButton createDecreaseButton(int orientation) {
        return vacio();
    }

    @Override
    protected JButton createIncreaseButton(int orientation) {
        return vacio();
    }

    private static JButton vacio() {
        JButton b = new JButton();
        b.setPreferredSize(new Dimension(0, 0));
        b.setMinimumSize(new Dimension(0, 0));
        b.setMaximumSize(new Dimension(0, 0));
        return b;
    }

    @Override
    protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
        // sin fondo: solo se ve el deslizador
    }

    @Override
    protected void paintThumb(Graphics g0, JComponent c, Rectangle r) {
        if (r.isEmpty() || !scrollbar.isEnabled()) {
            return;
        }
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(isThumbRollover() || isDragging ? Tema.TEXTO_SUAVE : Tema.BORDE);
        g.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 8, 8);
        g.dispose();
    }
}
