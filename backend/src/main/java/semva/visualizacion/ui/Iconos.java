package semva.visualizacion.ui;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/** Iconos simples dibujados con trazos (no necesitan archivos de imagen). */
final class Iconos {

    enum Tipo { USUARIO, CANDADO, OJO, OJO_TACHADO, ADVERTENCIA, ERROR, SALIR, FLECHA_ABAJO, FLECHA_DERECHA, GRAFICO,
        RELOJ, NODOS }

    private Iconos() { }

    static Icon de(Tipo tipo, int tamano, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g0, int x, int y) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
                g.translate(x, y);
                g.scale(tamano / 24.0, tamano / 24.0);
                g.setColor(color);
                g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                dibujar(g, tipo, color);
                g.dispose();
            }

            @Override
            public int getIconWidth() {
                return tamano;
            }

            @Override
            public int getIconHeight() {
                return tamano;
            }
        };
    }

    /** Dibuja en una cuadrícula de 24 x 24. */
    private static void dibujar(Graphics2D g, Tipo tipo, Color color) {
        switch (tipo) {
            case USUARIO -> {
                g.fill(new Ellipse2D.Double(8, 3.5, 8, 8));
                Path2D cuerpo = new Path2D.Double();
                cuerpo.moveTo(4, 21);
                cuerpo.curveTo(4, 14.5, 20, 14.5, 20, 21);
                cuerpo.closePath();
                g.fill(cuerpo);
            }
            case CANDADO -> {
                g.fill(new RoundRectangle2D.Double(5, 10.5, 14, 10.5, 3, 3));
                g.draw(new Arc2D.Double(7.5, 3, 9, 14, 0, 180, Arc2D.OPEN));
                g.setColor(Tema.BLANCO);
                g.fill(new Ellipse2D.Double(10.8, 13.8, 2.6, 2.6));
                g.fill(new RoundRectangle2D.Double(11.5, 15, 1.2, 3, 1, 1));
            }
            case OJO, OJO_TACHADO -> {
                Path2D ojo = new Path2D.Double();
                ojo.moveTo(2, 12);
                ojo.curveTo(6, 4.5, 18, 4.5, 22, 12);
                ojo.curveTo(18, 19.5, 6, 19.5, 2, 12);
                g.draw(ojo);
                g.fill(new Ellipse2D.Double(9, 9, 6, 6));
                if (tipo == Tipo.OJO_TACHADO) {
                    g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.draw(new Line2D.Double(4, 20, 20, 4));
                }
            }
            case ADVERTENCIA -> {
                Path2D t = new Path2D.Double();
                t.moveTo(12, 3);
                t.lineTo(22, 20.5);
                t.lineTo(2, 20.5);
                t.closePath();
                g.fill(t);
                g.setColor(Tema.BLANCO);
                g.fill(new RoundRectangle2D.Double(11, 9, 2, 6, 1.5, 1.5));
                g.fill(new Ellipse2D.Double(10.9, 16, 2.2, 2.2));
            }
            case ERROR -> {
                g.fill(new Ellipse2D.Double(2.5, 2.5, 19, 19));
                g.setColor(Tema.BLANCO);
                g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Double(8.5, 8.5, 15.5, 15.5));
                g.draw(new Line2D.Double(15.5, 8.5, 8.5, 15.5));
            }
            case SALIR -> {
                g.draw(new RoundRectangle2D.Double(3, 3, 10, 18, 3, 3));
                g.draw(new Line2D.Double(10, 12, 21, 12));
                g.draw(new Line2D.Double(17, 8, 21, 12));
                g.draw(new Line2D.Double(17, 16, 21, 12));
            }
            case FLECHA_DERECHA -> {
                g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Double(9, 5, 16, 12));
                g.draw(new Line2D.Double(16, 12, 9, 19));
            }
            case GRAFICO -> {
                g.fill(new RoundRectangle2D.Double(3.5, 13, 4.5, 8, 1.5, 1.5));
                g.fill(new RoundRectangle2D.Double(9.8, 8, 4.5, 13, 1.5, 1.5));
                g.fill(new RoundRectangle2D.Double(16, 3, 4.5, 18, 1.5, 1.5));
            }
            case RELOJ -> {
                g.draw(new Ellipse2D.Double(3, 3, 18, 18));
                g.draw(new Line2D.Double(12, 7.5, 12, 12));
                g.draw(new Line2D.Double(12, 12, 15.5, 14));
            }
            case NODOS -> {
                g.draw(new Line2D.Double(12, 12, 5, 6));
                g.draw(new Line2D.Double(12, 12, 19, 6));
                g.draw(new Line2D.Double(12, 12, 12, 20));
                g.fill(new Ellipse2D.Double(8.5, 8.5, 7, 7));
                g.fill(new Ellipse2D.Double(2.5, 3.5, 5, 5));
                g.fill(new Ellipse2D.Double(16.5, 3.5, 5, 5));
                g.fill(new Ellipse2D.Double(9.5, 17.5, 5, 5));
            }
            case FLECHA_ABAJO -> {
                g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Double(6, 9, 12, 15));
                g.draw(new Line2D.Double(12, 15, 18, 9));
            }
        }
    }
}
