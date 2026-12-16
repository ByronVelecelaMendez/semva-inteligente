package semva.visualizacion.ui;

import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Ellipse2D;
import java.util.List;

/** RD-05: grafico de dispersion de dos variables (cada punto es un momento medido en un nodo). */
class GraficoDispersion extends GraficoBase {

    /** Un punto: nodo (define el color), valor X, valor Y y texto del tooltip. */
    record Punto(int idNodo, String nombreNodo, double x, double y, String momento) { }

    private List<Punto> puntos = List.of();
    private String nombreX = "";
    private String nombreY = "";
    private String unidadX = "";
    private String unidadY = "";

    GraficoDispersion() {
        mensajeVacio = "No hay lecturas de ambas variables en el período";
    }

    void setDatos(List<Punto> puntos, String nombreX, String unidadX, String nombreY, String unidadY) {
        this.puntos = puntos;
        this.nombreX = nombreX;
        this.unidadX = unidadX;
        this.nombreY = nombreY;
        this.unidadY = unidadY;
        repaint();
    }

    @Override
    protected boolean hayDatos() {
        return !puntos.isEmpty();
    }

    @Override
    protected void dibujar(Graphics2D g, int ancho, int alto) {
        Rectangle plot = new Rectangle(52, 20, ancho - 52 - 16, alto - 20 - 62);
        double xmin = Double.MAX_VALUE;
        double xmax = -Double.MAX_VALUE;
        double ymin = Double.MAX_VALUE;
        double ymax = -Double.MAX_VALUE;
        for (Punto p : puntos) {
            xmin = Math.min(xmin, p.x());
            xmax = Math.max(xmax, p.x());
            ymin = Math.min(ymin, p.y());
            ymax = Math.max(ymax, p.y());
        }
        List<Double> ty = ticks(ymin, ymax, 4);
        List<Double> tx = ticks(xmin, xmax, 5);
        double y0 = ty.get(0);
        double y1 = ty.get(ty.size() - 1);
        double x0 = tx.get(0);
        double x1 = tx.get(tx.size() - 1);
        ejeY(g, plot, y0, y1, ty);
        FontMetrics fm = g.getFontMetrics();
        for (double t : tx) {
            int x = (int) Math.round(plot.x + (t - x0) / (x1 - x0) * plot.width);
            g.setColor(Paleta.TEXTO_SUAVE);
            String s = num(t);
            g.drawString(s, x - fm.stringWidth(s) / 2, plot.y + plot.height + 16);
        }
        g.setColor(Paleta.TEXTO_SUAVE);
        String ejeX = nombreX + " (" + unidadX + ")";
        g.drawString(ejeX, plot.x + plot.width / 2 - fm.stringWidth(ejeX) / 2, plot.y + plot.height + 32);
        g.drawString(ajustar(g, nombreY + " (" + unidadY + ")", plot.width), plot.x, 12);

        for (Punto p : puntos) {
            double x = plot.x + (p.x() - x0) / (x1 - x0) * plot.width;
            double y = plot.y + plot.height - (p.y() - y0) / (y1 - y0) * plot.height;
            Color c = Paleta.serie(p.idNodo());
            g.setColor(Paleta.SUPERFICIE);
            g.fill(new Ellipse2D.Double(x - 5, y - 5, 10, 10));
            g.setColor(c);
            g.fill(new Ellipse2D.Double(x - 4, y - 4, 8, 8));
            zona(new Ellipse2D.Double(x - 7, y - 7, 14, 14), p.nombreNodo() + " · " + p.momento() + " — "
                    + nombreX + ": " + num(p.x()) + " " + unidadX + " · " + nombreY + ": " + num(p.y()) + " " + unidadY);
        }

        // leyenda por nodo
        java.util.Map<Integer, String> nodos = new java.util.TreeMap<>();
        for (Punto p : puntos) {
            nodos.putIfAbsent(p.idNodo(), p.nombreNodo());
        }
        if (nodos.size() > 1) {
            int x = plot.x;
            int y = alto - 8;
            for (var e : nodos.entrySet()) {
                int w = fm.stringWidth(e.getValue()) + 24;
                if (x + w > ancho - 8) {
                    break;
                }
                g.setColor(Paleta.serie(e.getKey()));
                g.fillOval(x, y - 9, 9, 9);
                g.setColor(Paleta.TEXTO_SUAVE);
                g.drawString(e.getValue(), x + 14, y);
                x += w + 4;
            }
        }
    }
}
