package semva.visualizacion.ui;

import semva.visualizacion.Calculos.Intervalo;

import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/** RD-04: histograma, la frecuencia de lecturas en cada intervalo de valores. */
class GraficoHistograma extends GraficoBase {

    private List<Intervalo> intervalos = List.of();
    private String unidad = "";

    void setDatos(List<Intervalo> intervalos, String unidad) {
        this.intervalos = intervalos;
        this.unidad = unidad;
        repaint();
    }

    @Override
    protected boolean hayDatos() {
        return !intervalos.isEmpty();
    }

    @Override
    protected void dibujar(Graphics2D g, int ancho, int alto) {
        Rectangle plot = new Rectangle(48, 22, ancho - 48 - 14, alto - 22 - 44);
        long max = 0;
        for (Intervalo i : intervalos) {
            max = Math.max(max, i.frecuencia());
        }
        List<Double> ticks = ticks(0, max * 1.1, 4);
        double ymax = ticks.get(ticks.size() - 1);
        ejeY(g, plot, 0, ymax, ticks);
        FontMetrics fm = g.getFontMetrics();
        int n = intervalos.size();
        double hueco = plot.width / (double) n;
        for (int i = 0; i < n; i++) {
            Intervalo it = intervalos.get(i);
            int h = (int) Math.round(it.frecuencia() / ymax * plot.height);
            int x = (int) Math.round(plot.x + hueco * i) + 1;
            int w = (int) Math.round(hueco) - 2;
            int arriba = plot.y + plot.height - h;
            if (h > 0) {
                Shape recorte = g.getClip();
                g.clipRect(x, arriba, w, h);
                g.setColor(Paleta.serie(1));
                g.fill(new RoundRectangle2D.Double(x, arriba, w, h + 8, 8, 8));
                g.setClip(recorte);
                if (hueco > 22) {
                    String f = String.valueOf(it.frecuencia());
                    g.setColor(Paleta.TEXTO);
                    g.drawString(f, x + w / 2 - fm.stringWidth(f) / 2, arriba - 4);
                }
            }
            zona(new Rectangle(x, plot.y, w, plot.height),
                    num(it.desde()) + " a " + num(it.hasta()) + " " + unidad + ": " + it.frecuencia() + " lecturas");
        }
        int marcas = Math.min(5, n);
        for (int k = 0; k <= marcas; k++) {
            double valor = intervalos.get(0).desde()
                    + (intervalos.get(n - 1).hasta() - intervalos.get(0).desde()) * k / marcas;
            String s = num(valor);
            int x = plot.x + (int) Math.round(plot.width * (double) k / marcas);
            g.setColor(Paleta.TEXTO_SUAVE);
            g.drawString(s, x - fm.stringWidth(s) / 2, plot.y + plot.height + 16);
        }
        String titulo = "Valor (" + unidad + ")  ·  eje vertical: número de lecturas";
        g.setColor(Paleta.TEXTO_SUAVE);
        g.drawString(ajustar(g, titulo, plot.width), plot.x, alto - 6);
    }
}
