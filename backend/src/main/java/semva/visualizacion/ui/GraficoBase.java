package semva.visualizacion.ui;

import javax.swing.JPanel;
import javax.swing.ToolTipManager;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Base de los cinco graficos: dibuja el mensaje "sin datos", prepara el suavizado y guarda las
 * zonas sensibles al mouse para mostrar el valor exacto (tooltip) al pasar el cursor.
 */
abstract class GraficoBase extends JPanel {

    private static final NumberFormat NUMERO = NumberFormat.getNumberInstance(new Locale("es", "EC"));

    static {
        NUMERO.setMaximumFractionDigits(2);
    }

    /** Area del grafico que muestra un texto al pasar el mouse. */
    record Zona(Shape forma, String texto) { }

    private final List<Zona> zonas = new ArrayList<>();
    protected String mensajeVacio = "No hay lecturas en el período";

    GraficoBase() {
        setOpaque(true);
        setBackground(Paleta.SUPERFICIE);
        setPreferredSize(new Dimension(380, 270));
        ToolTipManager.sharedInstance().registerComponent(this);
    }

    protected abstract boolean hayDatos();

    /** Dibuja el grafico completo; registre con {@link #zona} lo que deba mostrar tooltip. */
    protected abstract void dibujar(Graphics2D g, int ancho, int alto);

    final void zona(Shape forma, String texto) {
        zonas.add(new Zona(forma, texto));
    }

    /** Texto que se mostraria al pasar el mouse por ese punto, o null si no hay nada. */
    public String textoEn(Point p) {
        for (int i = zonas.size() - 1; i >= 0; i--) {
            if (zonas.get(i).forma().contains(p)) {
                return zonas.get(i).texto();
            }
        }
        return null;
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        return textoEn(e.getPoint());
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        zonas.clear();
        g.setFont(getFont().deriveFont(11.5f));
        if (hayDatos()) {
            dibujar(g, getWidth(), getHeight());
        } else {
            g.setColor(Paleta.TEXTO_SUAVE);
            FontMetrics fm = g.getFontMetrics();
            g.drawString(mensajeVacio, (getWidth() - fm.stringWidth(mensajeVacio)) / 2, getHeight() / 2);
        }
        g.dispose();
    }

    // ---- ayudas de dibujo ----

    /** Numero con coma decimal y hasta 2 decimales (27,4). */
    static String num(double valor) {
        return NUMERO.format(valor);
    }

    /** Valores "bonitos" para un eje (0, 5, 10...) que cubren de min a max con unos cuantos pasos. */
    static List<Double> ticks(double min, double max, int cuantos) {
        double span = max - min;
        if (span <= 0) {
            span = Math.abs(max) > 0 ? Math.abs(max) : 1;
        }
        double bruto = span / Math.max(1, cuantos);
        double magnitud = Math.pow(10, Math.floor(Math.log10(bruto)));
        double r = bruto / magnitud;
        double paso = (r < 1.5 ? 1 : r < 3 ? 2 : r < 7 ? 5 : 10) * magnitud;
        double inicio = Math.floor(min / paso) * paso;
        double fin = Math.ceil(max / paso) * paso;
        if (fin <= inicio) {
            fin = inicio + paso;   // todos los valores iguales: el eje debe tener al menos dos marcas
        }
        List<Double> lista = new ArrayList<>();
        for (double v = inicio; v <= fin + paso / 2; v += paso) {
            lista.add(new BigDecimal(v).setScale(6, RoundingMode.HALF_UP).doubleValue());
        }
        return lista;
    }

    /** Rejilla horizontal con los valores del eje Y a la izquierda. */
    static void ejeY(Graphics2D g, Rectangle plot, double min, double max, List<Double> ticks) {
        FontMetrics fm = g.getFontMetrics();
        for (double t : ticks) {
            int y = (int) Math.round(plot.y + plot.height - (t - min) / (max - min) * plot.height);
            g.setColor(t == min ? Paleta.EJE : Paleta.REJILLA);
            g.drawLine(plot.x, y, plot.x + plot.width, y);
            g.setColor(Paleta.TEXTO_SUAVE);
            String s = num(t);
            g.drawString(s, plot.x - 6 - fm.stringWidth(s), y + fm.getAscent() / 2 - 1);
        }
    }

    /** Texto con un halo blanco, para que se lea aunque pase una linea por detras. */
    static void textoConHalo(Graphics2D g, String texto, int x, int y) {
        g.setColor(Paleta.SUPERFICIE);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                g.drawString(texto, x + dx, y + dy);
            }
        }
        g.setColor(Paleta.TEXTO_SUAVE);
        g.drawString(texto, x, y);
    }

    /** Recorta un texto con "..." para que quepa en el ancho dado. */
    static String ajustar(Graphics2D g, String texto, int ancho) {
        FontMetrics fm = g.getFontMetrics();
        if (fm.stringWidth(texto) <= ancho) {
            return texto;
        }
        String t = texto;
        while (t.length() > 1 && fm.stringWidth(t + "...") > ancho) {
            t = t.substring(0, t.length() - 1);
        }
        return t + "...";
    }
}
