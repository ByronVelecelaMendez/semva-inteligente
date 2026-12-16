package semva.visualizacion.ui;

import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/** RD-01: grafico de barras (una barra por categoria, por ejemplo el promedio de cada nodo). */
class GraficoBarras extends GraficoBase {

    private List<String> etiquetas = List.of();
    private List<Double> valores = List.of();
    private List<Color> colores = List.of();
    private List<String> detalles = List.of();

    /** Un dato por barra; detalles es el texto que aparece al pasar el mouse. */
    void setDatos(List<String> etiquetas, List<Double> valores, List<Color> colores, List<String> detalles) {
        this.etiquetas = etiquetas;
        this.valores = valores;
        this.colores = colores;
        this.detalles = detalles;
        repaint();
    }

    @Override
    protected boolean hayDatos() {
        return !valores.isEmpty();
    }

    @Override
    protected void dibujar(Graphics2D g, int ancho, int alto) {
        Rectangle plot = new Rectangle(48, 22, ancho - 48 - 12, alto - 22 - 30);
        double max = 0;
        for (double v : valores) {
            max = Math.max(max, v);
        }
        List<Double> ticks = ticks(0, max * 1.08, 4);
        double ymax = ticks.get(ticks.size() - 1);
        ejeY(g, plot, 0, ymax, ticks);

        FontMetrics fm = g.getFontMetrics();
        int n = valores.size();
        double hueco = plot.width / (double) n;
        int ancho1 = (int) Math.min(28, hueco * 0.6);
        for (int i = 0; i < n; i++) {
            int x = (int) (plot.x + hueco * i + (hueco - ancho1) / 2);
            int alturaBarra = (int) Math.round(valores.get(i) / ymax * plot.height);
            int arriba = plot.y + plot.height - alturaBarra;
            // esquinas redondeadas solo arriba: se dibuja una barra mas alta y se recorta en la base
            java.awt.Shape recorte = g.getClip();
            g.clipRect(x, arriba, ancho1, alturaBarra);
            g.setColor(colores.get(i));
            g.fill(new RoundRectangle2D.Double(x, arriba, ancho1, alturaBarra + 8, 8, 8));
            g.setClip(recorte);

            String valor = num(valores.get(i));
            g.setColor(Paleta.TEXTO);
            g.drawString(valor, x + ancho1 / 2 - fm.stringWidth(valor) / 2, arriba - 4);
            String etiqueta = ajustar(g, etiquetas.get(i), (int) hueco - 4);
            g.setColor(Paleta.TEXTO_SUAVE);
            g.drawString(etiqueta, (int) (plot.x + hueco * i + hueco / 2 - fm.stringWidth(etiqueta) / 2.0),
                    plot.y + plot.height + 16);
            zona(new Rectangle((int) (plot.x + hueco * i), plot.y, (int) hueco, plot.height), detalles.get(i));
        }
    }
}
