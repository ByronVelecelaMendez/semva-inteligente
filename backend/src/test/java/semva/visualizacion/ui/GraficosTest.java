package semva.visualizacion.ui;

import org.junit.jupiter.api.Test;
import semva.visualizacion.Calculos.Intervalo;

import java.awt.Color;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Pinta cada grafico en una imagen (sin abrir ventanas) con datos y sin datos. */
class GraficosTest {

    static BufferedImage pintar(GraficoBase g) {
        g.setSize(400, 300);
        BufferedImage img = new BufferedImage(400, 300, BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g2 = img.createGraphics();
        g.paint(g2);
        g2.dispose();
        return img;
    }

    static boolean hayPixelesDeColor(BufferedImage img) {
        for (int x = 0; x < img.getWidth(); x++) {
            for (int y = 0; y < img.getHeight(); y++) {
                if (img.getRGB(x, y) == Paleta.serie(1).getRGB()) {
                    return true;
                }
            }
        }
        return false;
    }

    @Test
    void barrasConDatosYSinDatos() {
        GraficoBarras g = new GraficoBarras();
        pintar(g);
        assertNull(g.textoEn(new Point(100, 100)));
        g.setDatos(List.of("Nodo 1", "Nodo 2"), List.of(25.5, 30.0), List.of(Paleta.serie(1), Paleta.serie(2)),
                List.of("detalle uno", "detalle dos"));
        BufferedImage img = pintar(g);
        assertTrue(hayPixelesDeColor(img));
        assertEquals("detalle uno", g.textoEn(new Point(100, 100)));
        assertEquals("detalle dos", g.textoEn(new Point(300, 100)));
    }

    @Test
    void lineasConUnPuntoYConVarios() {
        GraficoLineas g = new GraficoLineas();
        var t = LocalDateTime.of(2026, 12, 14, 8, 0);
        g.setDatos(List.of(new GraficoLineas.Serie("Nodo 1", Paleta.serie(1), List.of(t), List.of(20.0))), "°C");
        assertTrue(hayPixelesDeColor(pintar(g)));
        g.setDatos(List.of(
                new GraficoLineas.Serie("Nodo 1", Paleta.serie(1), List.of(t, t.plusHours(1), t.plusHours(2)), List.of(20.0, 22.0, 21.0)),
                new GraficoLineas.Serie("Nodo 2", Paleta.serie(2), List.of(t, t.plusHours(2)), List.of(25.0, 26.0))), "°C");
        assertTrue(hayPixelesDeColor(pintar(g)));
        g.setDatos(List.of(), "°C");
        pintar(g);
    }

    @Test
    void circularMuestraPorcentajeEnElTooltip() {
        GraficoCircular g = new GraficoCircular();
        g.setDatos(List.of("Temperatura", "Humedad"), List.of(3L, 1L), List.of(Paleta.serie(1), Paleta.serie(2)));
        BufferedImage img = pintar(g);
        assertTrue(hayPixelesDeColor(img));
        String texto = null;
        for (int x = 0; x < 400 && texto == null; x += 5) {
            for (int y = 0; y < 300 && texto == null; y += 5) {
                texto = g.textoEn(new Point(x, y));
            }
        }
        assertNotNull(texto);
        assertTrue(texto.contains("alertas"));
        g.setDatos(List.of(), List.of(), List.of());
        pintar(g);
        g.setDatos(List.of("A"), List.of(0L), List.of(Color.RED));
        pintar(g);
    }

    @Test
    void porcentajeConComa() {
        assertEquals("60%", GraficoCircular.porcentaje(24, 40));
        assertEquals("33,3%", GraficoCircular.porcentaje(1, 3));
    }

    @Test
    void histogramaYDispersion() {
        GraficoHistograma h = new GraficoHistograma();
        h.setDatos(List.of(new Intervalo(0, 5, 2), new Intervalo(5, 10, 7)), "°C");
        assertTrue(hayPixelesDeColor(pintar(h)));
        h.setDatos(List.of(new Intervalo(7, 7, 2)), "°C");
        pintar(h);
        h.setDatos(List.of(), "°C");
        pintar(h);

        GraficoDispersion d = new GraficoDispersion();
        d.setDatos(List.of(new GraficoDispersion.Punto(1, "Nodo 1", 20, 60, "2026-12-14 08:00")), "Temperatura", "°C", "Humedad", "%");
        assertTrue(hayPixelesDeColor(pintar(d)));
        d.setDatos(List.of(), "Temperatura", "°C", "Humedad", "%");
        pintar(d);
    }

    @Test
    void ticksCubrenElRango() {
        var t = GraficoBase.ticks(13.1, 39.6, 4);
        assertTrue(t.get(0) <= 13.1);
        assertTrue(t.get(t.size() - 1) >= 39.6);
        var plano = GraficoBase.ticks(5, 5, 4);
        assertTrue(plano.size() >= 2);
    }
}
