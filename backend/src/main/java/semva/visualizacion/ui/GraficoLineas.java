package semva.visualizacion.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** RD-02: grafico de lineas en el tiempo (una linea por nodo). */
class GraficoLineas extends GraficoBase {

    /** Una linea del grafico. */
    record Serie(String nombre, Color color, List<LocalDateTime> x, List<Double> y) { }

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    private List<Serie> series = List.of();
    private String unidad = "";

    void setDatos(List<Serie> series, String unidad) {
        this.series = series;
        this.unidad = unidad;
        repaint();
    }

    @Override
    protected boolean hayDatos() {
        return series.stream().anyMatch(s -> !s.x().isEmpty());
    }

    @Override
    protected void dibujar(Graphics2D g, int ancho, int alto) {
        boolean leyenda = series.size() > 1;
        FontMetrics fmLeyenda = g.getFontMetrics();
        int filasLeyenda = 0;
        if (leyenda) {
            filasLeyenda = 1;
            int usado = 52;
            for (Serie s : series) {
                int w = fmLeyenda.stringWidth(s.nombre()) + 32;
                if (usado + w > ancho - 8) {
                    filasLeyenda++;
                    usado = 52;
                }
                usado += w;
            }
        }
        int pie = leyenda ? 36 + filasLeyenda * 16 : 34;
        Rectangle plot = new Rectangle(52, 16, ancho - 52 - 16, alto - 16 - pie);

        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        LocalDateTime t0 = null;
        LocalDateTime t1 = null;
        for (Serie s : series) {
            for (int i = 0; i < s.x().size(); i++) {
                min = Math.min(min, s.y().get(i));
                max = Math.max(max, s.y().get(i));
                if (t0 == null || s.x().get(i).isBefore(t0)) {
                    t0 = s.x().get(i);
                }
                if (t1 == null || s.x().get(i).isAfter(t1)) {
                    t1 = s.x().get(i);
                }
            }
        }
        double margen = (max - min) * 0.1;
        if (margen == 0) {
            margen = Math.max(1, Math.abs(max) * 0.1);
        }
        List<Double> ticks = ticks(min - margen, max + margen, 4);
        double ymin = ticks.get(0);
        double ymax = ticks.get(ticks.size() - 1);
        ejeY(g, plot, ymin, ymax, ticks);
        if (!unidad.isEmpty()) {
            g.setColor(Paleta.TEXTO_SUAVE);
            g.drawString(unidad, 4, plot.y - 4 < 10 ? 10 : plot.y - 4);
        }

        long total = Math.max(1, Duration.between(t0, t1).toSeconds());
        FontMetrics fm = g.getFontMetrics();
        int marcas = Math.max(2, Math.min(5, plot.width / 90));
        for (int i = 0; i < marcas; i++) {
            LocalDateTime t = t0.plusSeconds(total * i / (marcas - 1));
            int x = xDe(plot, t0, total, t);
            String s = HORA.format(t);
            g.setColor(Paleta.TEXTO_SUAVE);
            int tx = Math.max(plot.x - 10, Math.min(x - fm.stringWidth(s) / 2, plot.x + plot.width - fm.stringWidth(s)));
            g.drawString(s, tx, plot.y + plot.height + 16);
        }

        for (Serie s : series) {
            Path2D.Double linea = new Path2D.Double();
            for (int i = 0; i < s.x().size(); i++) {
                double x = xDe(plot, t0, total, s.x().get(i));
                double y = plot.y + plot.height - (s.y().get(i) - ymin) / (ymax - ymin) * plot.height;
                if (i == 0) {
                    linea.moveTo(x, y);
                } else {
                    linea.lineTo(x, y);
                }
            }
            g.setColor(s.color());
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(linea);
            g.setStroke(new BasicStroke(1f));
            boolean marcarPuntos = s.x().size() <= 40;
            for (int i = 0; i < s.x().size(); i++) {
                double x = xDe(plot, t0, total, s.x().get(i));
                double y = plot.y + plot.height - (s.y().get(i) - ymin) / (ymax - ymin) * plot.height;
                if (marcarPuntos || s.x().size() == 1) {
                    g.setColor(Paleta.SUPERFICIE);
                    g.fill(new Ellipse2D.Double(x - 5, y - 5, 10, 10));
                    g.setColor(s.color());
                    g.fill(new Ellipse2D.Double(x - 4, y - 4, 8, 8));
                }
                zona(new Ellipse2D.Double(x - 7, y - 7, 14, 14),
                        s.nombre() + " · " + HORA.format(s.x().get(i)) + " · " + num(s.y().get(i)) + " " + unidad);
            }
        }

        if (leyenda) {
            int x = plot.x;
            int y = alto - 10 - (filasLeyenda - 1) * 16;
            for (Serie s : series) {
                int w = fm.stringWidth(s.nombre()) + 26;
                if (x + w > ancho - 8) {
                    x = plot.x;
                    y += 16;
                }
                g.setColor(s.color());
                g.fillRoundRect(x, y - 8, 12, 4, 2, 2);
                g.setColor(Paleta.TEXTO_SUAVE);
                g.drawString(s.nombre(), x + 17, y);
                x += w + 6;
            }
        }
    }

    private static int xDe(Rectangle plot, LocalDateTime t0, long total, LocalDateTime t) {
        if (total <= 1 && t.equals(t0)) {
            return plot.x + plot.width / 2;
        }
        return plot.x + (int) Math.round(Duration.between(t0, t).toSeconds() / (double) total * plot.width);
    }
}
