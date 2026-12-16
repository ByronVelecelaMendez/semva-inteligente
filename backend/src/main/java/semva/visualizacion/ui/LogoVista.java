package semva.visualizacion.ui;

import javax.swing.JComponent;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * Muestra el logo (PNG transparente) con la mejor calidad posible: lo reduce por pasos a los píxeles reales
 * de la pantalla (también con escala de Windows 125 % o 150 %), así no se ve borroso. Puede dibujarlo sobre
 * un fondo blanco redondeado para que se lea sobre el verde.
 */
final class LogoVista extends JComponent {

    private static BufferedImage original;

    private final int margen;
    private final boolean conFondo;
    private BufferedImage reducida;
    private int anchoReducida;

    LogoVista(int lado, int margen, boolean conFondo) {
        this.margen = margen;
        this.conFondo = conFondo;
        setPreferredSize(new Dimension(lado, lado));
        setMinimumSize(new Dimension(lado, lado));
        setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        BufferedImage logo = original();
        if (logo == null) {
            return;
        }
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        if (conFondo) {
            g.setColor(Tema.BLANCO);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
        }
        int lado = Math.min(getWidth(), getHeight()) - 2 * margen;
        double escala = g.getTransform().getScaleX();
        int pixeles = Math.max(16, (int) Math.round(lado * escala));
        if (reducida == null || anchoReducida != pixeles) {
            reducida = reducir(logo, pixeles);
            anchoReducida = pixeles;
        }
        g.drawImage(reducida, (getWidth() - lado) / 2, (getHeight() - lado) / 2, lado, lado, null);
        g.dispose();
    }

    private static synchronized BufferedImage original() {
        if (original == null) {
            original = Tema.imagenOriginal("logo.png");
        }
        return original;
    }

    /** Reduce una imagen cuadrada a "lado" píxeles, a la mitad cada vez, para conservar la nitidez. */
    static BufferedImage reducir(BufferedImage origen, int lado) {
        BufferedImage actual = origen;
        while (actual.getWidth() / 2 >= lado) {
            actual = pasar(actual, actual.getWidth() / 2);
        }
        return actual.getWidth() == lado ? actual : pasar(actual, lado);
    }

    private static BufferedImage pasar(BufferedImage origen, int lado) {
        BufferedImage destino = new BufferedImage(lado, lado, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = destino.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(origen, 0, 0, lado, lado, null);
        g.dispose();
        return destino;
    }
}
