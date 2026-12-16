package semva.visualizacion.ui;

import java.awt.Color;

/**
 * Colores de los graficos (diseño claro de SEMVA). Los colores de los cinco nodos son fijos en todos los
 * graficos; los tres siguientes completan la lista por si algun dia hay mas nodos.
 */
final class Paleta {

    static final Color SUPERFICIE = new Color(0xFFFFFF);
    static final Color TEXTO = new Color(0x333333);
    static final Color TEXTO_SUAVE = new Color(0x5A6577);
    static final Color REJILLA = new Color(0xE2E8F0);
    static final Color EJE = new Color(0x94A3B8);

    private static final Color[] SERIES = {
        new Color(0x1565C0), new Color(0xF57C00), new Color(0x2E7D32), new Color(0xF9A825),
        new Color(0xD81B60), new Color(0x6A4CE2), new Color(0x00897B), new Color(0x8D6E63),
    };

    /** Colores de las variables (del logo): termometro rojo, gota azul y sol amarillo. */
    private static final Color[] VARIABLES = {
        new Color(0xE53935), new Color(0x29B6F6), new Color(0xFBC02D),
    };

    private Paleta() { }

    /** Color de una serie por su numero (1, 2, 3...): el mismo nodo siempre tiene el mismo color. */
    static Color serie(int numero) {
        return SERIES[Math.floorMod(numero - 1, SERIES.length)];
    }

    /** Color de una variable por su id (1 temperatura, 2 humedad, 3 luminosidad). */
    static Color variable(int id) {
        return VARIABLES[Math.floorMod(id - 1, VARIABLES.length)];
    }
}
