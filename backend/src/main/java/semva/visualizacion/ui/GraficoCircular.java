package semva.visualizacion.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.util.List;

/** RD-03: grafico circular (por ejemplo alertas por variable) con leyenda de cantidad y porcentaje. */
class GraficoCircular extends GraficoBase {

    private List<String> etiquetas = List.of();
    private List<Long> valores = List.of();
    private List<Color> colores = List.of();

    GraficoCircular() {
        mensajeVacio = "No hay alertas en el período";
    }

    void setDatos(List<String> etiquetas, List<Long> valores, List<Color> colores) {
        this.etiquetas = etiquetas;
        this.valores = valores;
        this.colores = colores;
        repaint();
    }

    private long total() {
        long t = 0;
        for (long v : valores) {
            t += v;
        }
        return t;
    }

    @Override
    protected boolean hayDatos() {
        return total() > 0;
    }

    @Override
    protected void dibujar(Graphics2D g, int ancho, int alto) {
        FontMetrics fm = g.getFontMetrics();
        int filas = valores.size();
        int altoLeyenda = filas * 18 + 6;
        int diametro = Math.max(40, Math.min(ancho - 40, alto - altoLeyenda - 24));
        int cx = (ancho - diametro) / 2;
        int cy = 12;
        long total = total();
        double inicio = 90;
        for (int i = 0; i < filas; i++) {
            if (valores.get(i) <= 0) {
                continue;
            }
            double angulo = -360.0 * valores.get(i) / total;
            Arc2D.Double sector = new Arc2D.Double(cx, cy, diametro, diametro, inicio, angulo, Arc2D.PIE);
            g.setColor(colores.get(i));
            g.fill(sector);
            g.setColor(Paleta.SUPERFICIE);
            g.setStroke(new BasicStroke(2f));
            g.draw(sector);
            g.setStroke(new BasicStroke(1f));
            zona(sector, etiquetas.get(i) + ": " + valores.get(i) + " alertas (" + porcentaje(valores.get(i), total) + ")");
            inicio += angulo;
        }
        int y = cy + diametro + 20;
        int x = Math.max(12, ancho / 2 - 110);
        for (int i = 0; i < filas; i++) {
            g.setColor(colores.get(i));
            g.fillRoundRect(x, y - 10, 11, 11, 3, 3);
            g.setColor(Paleta.TEXTO);
            String texto = etiquetas.get(i) + " — " + valores.get(i) + " (" + porcentaje(valores.get(i), total) + ")";
            g.drawString(ajustar(g, texto, ancho - x - 12), x + 18, y);
            y += 18;
        }
    }

    static String porcentaje(long parte, long total) {
        return num(Math.round(parte * 1000.0 / total) / 10.0) + "%";
    }
}
