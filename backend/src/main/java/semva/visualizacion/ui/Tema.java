package semva.visualizacion.ui;

import javax.imageio.ImageIO;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.RenderingHints;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;

/**
 * Tema visual de SEMVA Inteligente (diseño de Stitch): colores, tipografía y fábrica de componentes.
 * Solo cambia el aspecto; no contiene lógica de negocio.
 */
public final class Tema {

    // ---- colores del sistema de diseño ----
    static final Color VERDE = new Color(0x0B6623);
    static final Color VERDE_CLARO = new Color(0x2E7D32);
    static final Color VERDE_FONDO = new Color(0xE8F5E9);
    static final Color HOJA = new Color(0x7CC22B);
    static final Color AZUL = new Color(0x1565C0);
    static final Color AZUL_FONDO = new Color(0xE3F2FD);
    static final Color ROJO = new Color(0xD32F2F);
    static final Color ROJO_FONDO = new Color(0xFFF5F5);
    static final Color FONDO = new Color(0xF5F7FA);
    static final Color BLANCO = Color.WHITE;
    static final Color TEXTO = new Color(0x333333);
    static final Color TEXTO_SUAVE = new Color(0x5A6577);
    static final Color BORDE = new Color(0xCBD5E1);
    static final Color FILA_ALTERNA = new Color(0xF0F4F8);

    static final int RADIO = 8;
    static final String VERSION = "v1.0.0";
    static final String PIE = "Grupo 4 · UPSE · Arquitectura y Organización de Computadoras";

    private static String familia;

    private Tema() { }

    /** Inter si está instalada; si no, Segoe UI (Windows) o la fuente genérica. */
    static String familia() {
        if (familia == null) {
            var disponibles = Arrays.asList(
                    GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
            familia = disponibles.contains("Inter") ? "Inter"
                    : disponibles.contains("Segoe UI") ? "Segoe UI" : Font.SANS_SERIF;
        }
        return familia;
    }

    static Font fuente(int estilo, float tamano) {
        return new Font(familia(), estilo, 1).deriveFont(estilo, tamano);
    }

    /** Aplica colores, tipografía y controles propios (botones, campos, listas, barras) a toda la aplicación. */
    public static void instalar() {
        try {
            UIManager.setLookAndFeel(new javax.swing.plaf.metal.MetalLookAndFeel());
        } catch (Exception e) {
            // si no se puede, se queda el aspecto por defecto
        }
        registrar("ButtonUI", BotonUI.class);
        registrar("ComboBoxUI", ComboUI.class);
        registrar("TextFieldUI", CampoUI.Texto.class);
        registrar("FormattedTextFieldUI", CampoUI.Texto.class);
        registrar("PasswordFieldUI", CampoUI.Clave.class);
        registrar("ScrollBarUI", BarraUI.class);
        FontUIResource normal = new FontUIResource(fuente(Font.PLAIN, 14f));
        for (String clave : new String[] {"Label.font", "TextField.font", "ComboBox.font", "Table.font",
                "OptionPane.messageFont", "OptionPane.buttonFont", "MenuBar.font", "Menu.font",
                "MenuItem.font", "ToolTip.font", "TextArea.font", "List.font", "CheckBox.font",
                "PopupMenu.font", "FileChooser.listFont"}) {
            UIManager.put(clave, normal);
        }
        UIManager.put("TableHeader.font", new FontUIResource(fuente(Font.BOLD, 12f)));
        UIManager.put("Panel.background", new ColorUIResource(FONDO));
        UIManager.put("Label.foreground", new ColorUIResource(TEXTO));
        UIManager.put("OptionPane.background", new ColorUIResource(BLANCO));
        UIManager.put("OptionPane.messageForeground", new ColorUIResource(TEXTO));
        UIManager.put("ScrollPane.background", new ColorUIResource(BLANCO));
        UIManager.put("Table.background", new ColorUIResource(BLANCO));
        UIManager.put("ToolTip.background", new ColorUIResource(0x1E293B));
        UIManager.put("ToolTip.foreground", new ColorUIResource(0xF5F7FA));
        UIManager.put("ToolTip.border", BorderFactory.createEmptyBorder(5, 8, 5, 8));
        // menu superior (Archivo, Datos, Consultas, Ayuda): plano y claro
        UIManager.put("MenuBar.gradient", null);
        UIManager.put("MenuBar.background", new ColorUIResource(BLANCO));
        UIManager.put("MenuBar.border", BorderFactory.createMatteBorder(0, 0, 1, 0, BORDE));
        UIManager.put("MenuBar.foreground", new ColorUIResource(TEXTO));
        UIManager.put("Menu.background", new ColorUIResource(BLANCO));
        UIManager.put("Menu.foreground", new ColorUIResource(TEXTO));
        UIManager.put("Menu.selectionBackground", new ColorUIResource(VERDE_FONDO));
        UIManager.put("Menu.selectionForeground", new ColorUIResource(TEXTO));
        UIManager.put("Menu.acceleratorForeground", new ColorUIResource(TEXTO_SUAVE));
        UIManager.put("MenuItem.background", new ColorUIResource(BLANCO));
        UIManager.put("MenuItem.foreground", new ColorUIResource(TEXTO));
        UIManager.put("MenuItem.selectionBackground", new ColorUIResource(VERDE_FONDO));
        UIManager.put("MenuItem.selectionForeground", new ColorUIResource(TEXTO));
        UIManager.put("MenuItem.disabledForeground", new ColorUIResource(0x94A3B8));
        UIManager.put("Menu.disabledForeground", new ColorUIResource(0x94A3B8));
        UIManager.put("PopupMenu.background", new ColorUIResource(BLANCO));
        UIManager.put("PopupMenu.border", BorderFactory.createLineBorder(BORDE));
        UIManager.put("MenuItem.border", BorderFactory.createEmptyBorder(5, 10, 5, 10));
        UIManager.put("Menu.border", BorderFactory.createEmptyBorder(5, 10, 5, 10));
        UIManager.put("List.selectionBackground", new ColorUIResource(VERDE_FONDO));
        UIManager.put("List.selectionForeground", new ColorUIResource(TEXTO));
        UIManager.put("TextField.selectionBackground", new ColorUIResource(0xC8E6C9));
        UIManager.put("Table.selectionBackground", new ColorUIResource(VERDE_FONDO));
        UIManager.put("Table.selectionForeground", new ColorUIResource(TEXTO));
    }

    private static void registrar(String clave, Class<?> ui) {
        UIManager.put(clave, ui.getName());
        UIManager.put(ui.getName(), ui);
    }

    // ---- textos ----

    static JLabel titulo(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(fuente(Font.BOLD, 24f));
        l.setForeground(TEXTO);
        return l;
    }

    static JLabel subtitulo(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(fuente(Font.PLAIN, 12f));
        l.setForeground(TEXTO_SUAVE);
        return l;
    }

    /** Etiqueta pequeña encima de un campo (Período, Desde, Nodo...). */
    static JLabel etiquetaCampo(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(fuente(Font.BOLD, 12f));
        l.setForeground(TEXTO);
        return l;
    }

    // ---- botones ----

    enum Estilo { PRIMARIO, SECUNDARIO, TRANSPARENTE, ICONO }

    static JButton boton(String texto, Estilo estilo) {
        JButton b = new JButton(texto);
        b.putClientProperty(BotonUI.ESTILO, estilo);
        return b;
    }

    static JButton primario(String texto) {
        return boton(texto, Estilo.PRIMARIO);
    }

    static JButton secundario(String texto) {
        return boton(texto, Estilo.SECUNDARIO);
    }

    // ---- contenedores ----

    /** Borde de tarjeta: línea gris clara con esquinas redondeadas y un margen interior. */
    static Border bordeTarjeta(int margen) {
        return BorderFactory.createCompoundBorder(new BordeRedondeado(BORDE, RADIO),
                BorderFactory.createEmptyBorder(margen, margen, margen, margen));
    }

    private static final class BordeRedondeado implements Border {
        private final Color color;
        private final int radio;

        BordeRedondeado(Color color, int radio) {
            this.color = color;
            this.radio = radio;
        }

        @Override
        public void paintBorder(Component c, Graphics g0, int x, int y, int ancho, int alto) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(color);
            g.drawRoundRect(x, y, ancho - 1, alto - 1, radio, radio);
            g.dispose();
        }

        @Override
        public java.awt.Insets getBorderInsets(Component c) {
            return new java.awt.Insets(1, 1, 1, 1);
        }

        @Override
        public boolean isBorderOpaque() {
            return false;
        }
    }

    /** Panel blanco con borde redondeado (tarjeta). */
    static javax.swing.JPanel tarjeta(java.awt.LayoutManager layout, int margen) {
        javax.swing.JPanel p = new javax.swing.JPanel(layout) {
            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(BLANCO);
                g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, RADIO, RADIO);
                g.dispose();
            }
        };
        p.setOpaque(false);
        p.setBorder(bordeTarjeta(margen));
        return p;
    }

    // ---- tablas ----

    /** Tabla con encabezado gris claro, filas alternas y sin rejilla pesada. */
    static void estiloTabla(JTable tabla) {
        tabla.setRowHeight(28);
        tabla.setShowVerticalLines(false);
        tabla.setShowHorizontalLines(true);
        tabla.setGridColor(new Color(0xE2E8F0));
        tabla.setIntercellSpacing(new Dimension(0, 1));
        tabla.setSelectionBackground(VERDE_FONDO);
        tabla.setSelectionForeground(TEXTO);
        tabla.setFillsViewportHeight(true);
        tabla.setFont(fuente(Font.PLAIN, 13f));
        JTableHeader h = tabla.getTableHeader();
        h.setReorderingAllowed(false);
        h.setPreferredSize(new Dimension(h.getPreferredSize().width, 34));
        h.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object valor, boolean sel, boolean foco,
                                                           int fila, int col) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, valor, false, false, fila, col);
                l.setFont(fuente(Font.BOLD, 12f));
                l.setForeground(TEXTO_SUAVE);
                l.setBackground(new Color(0xF0F4F8));
                l.setOpaque(true);
                l.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, BORDE),
                        BorderFactory.createEmptyBorder(0, 12, 0, 12)));
                var r = t.getColumnModel().getColumn(t.convertColumnIndexToModel(col) < t.getColumnCount()
                        ? col : 0).getCellRenderer();
                boolean derecha = r instanceof JLabel e && e.getHorizontalAlignment() == SwingConstants.RIGHT;
                l.setHorizontalAlignment(derecha ? SwingConstants.RIGHT : SwingConstants.LEFT);
                return l;
            }
        });
        DefaultTableCellRenderer base = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object valor, boolean sel, boolean foco,
                                                           int fila, int col) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, valor, sel, false, fila, col);
                l.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                if (!sel) {
                    l.setBackground(fila % 2 == 0 ? BLANCO : new Color(0xFAFBFD));
                }
                l.setForeground(TEXTO);
                return l;
            }
        };
        tabla.setDefaultRenderer(Object.class, base);
        tabla.setDefaultRenderer(String.class, base);
        tabla.setDefaultRenderer(Long.class, base);
        tabla.setDefaultRenderer(Integer.class, base);
        tabla.setDefaultRenderer(Number.class, base);
        tabla.setDefaultRenderer(java.math.BigDecimal.class, base);
    }

    /** Celda alineada a la derecha (números), con coma decimal si se pide. */
    static DefaultTableCellRenderer celdaDerecha(boolean comaDecimal) {
        DefaultTableCellRenderer r = new DefaultTableCellRenderer() {
            @Override
            protected void setValue(Object valor) {
                setText(valor == null ? "" : comaDecimal ? valor.toString().replace('.', ',') : valor.toString());
            }

            @Override
            public Component getTableCellRendererComponent(JTable t, Object valor, boolean sel, boolean foco,
                                                           int fila, int col) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, valor, sel, false, fila, col);
                l.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                if (!sel) {
                    l.setBackground(fila % 2 == 0 ? BLANCO : new Color(0xFAFBFD));
                }
                l.setForeground(TEXTO);
                return l;
            }
        };
        r.setHorizontalAlignment(SwingConstants.RIGHT);
        return r;
    }

    // ---- imágenes ----

    /** Carga una imagen de src/main/resources/img (null si no existe). */
    static java.awt.image.BufferedImage imagenOriginal(String nombre) {
        try (InputStream in = Tema.class.getResourceAsStream("/img/" + nombre)) {
            return in == null ? null : ImageIO.read(in);
        } catch (IOException e) {
            return null;
        }
    }

    /** Iconos de la ventana (barra de título y barra de tareas) en varios tamaños, con buena calidad. */
    static java.util.List<Image> iconosVentana() {
        java.awt.image.BufferedImage logo = imagenOriginal("logo.png");
        java.util.List<Image> lista = new java.util.ArrayList<>();
        if (logo != null) {
            for (int lado : new int[] {16, 24, 32, 48, 64, 128}) {
                lista.add(LogoVista.reducir(logo, lado));
            }
        }
        return lista;
    }

    /** Quita el relleno de un botón (para tarjetas del menú). */
    static void sinRelleno(AbstractButton b) {
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
    }
}
