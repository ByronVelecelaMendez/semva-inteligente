package semva.visualizacion.ui;

import java.awt.Color;

/**
 * Colores de los graficos. Fondo negro (dashboard). Los ocho colores de series estan ordenados para que se distingan
 * entre si (incluso con daltonismo) y el color de cada nodo es siempre el mismo.
 */
final class Paleta {

    static final Color SUPERFICIE = new Color(0x000000);
    static final Color TEXTO = new Color(0xF2F2F2);
    static final Color TEXTO_SUAVE = new Color(0xB3B3B3);
    static final Color REJILLA = new Color(0x2B2B2B);
    static final Color EJE = new Color(0x5A5A5A);

    private static final Color[] SERIES = {
        new Color(0x257DE0), new Color(0xF47230), new Color(0x00B894), new Color(0xF2A600),
        new Color(0xEE7FAC), new Color(0x008A17), new Color(0x6A4CE2), new Color(0xEC4647),
    };

    private Paleta() { }

    /** Color de una serie por su numero (1, 2, 3...): el mismo nodo o variable siempre tiene el mismo color. */
    static Color serie(int numero) {
        return SERIES[Math.floorMod(numero - 1, SERIES.length)];
    }
}
