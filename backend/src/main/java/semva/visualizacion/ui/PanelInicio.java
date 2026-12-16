package semva.visualizacion.ui;

import semva.modelo.Usuario;
import semva.visualizacion.DatosDashboard;
import semva.visualizacion.ServicioVisualizacion;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Menú principal: saludo, resumen del sistema (lecturas, alertas, nodos, última lectura) y accesos
 * rápidos a las opciones del Manual. Las opciones que el rol no permite aparecen bloqueadas.
 */
class PanelInicio extends Pantalla {

    private record FilaVariable(int id, String nombre, String unidad, java.math.BigDecimal minimo,
                                java.math.BigDecimal maximo) { }

    private record Resumen(long lecturas, long alertas, int nodos, LocalDateTime ultima,
                           java.util.List<FilaVariable> variables) { }

    private final ServicioVisualizacion servicio;
    private final Indicador lecturas = new Indicador("Lecturas registradas", Iconos.Tipo.GRAFICO, Tema.AZUL,
            new Color(0xE3F2FD));
    private final Indicador alertas = new Indicador("Alertas generadas", Iconos.Tipo.ADVERTENCIA,
            new Color(0xE65100), new Color(0xFFF3E0));
    private final Indicador nodos = new Indicador("Nodos de sensores", Iconos.Tipo.NODOS, Tema.VERDE,
            Tema.VERDE_FONDO);
    private final Indicador ultima = new Indicador("Última lectura", Iconos.Tipo.RELOJ, new Color(0x6A4CE2),
            new Color(0xEDE7F6));
    private final TarjetaVariables variables = new TarjetaVariables();

    PanelInicio(VentanaPrincipal ventana, ServicioVisualizacion servicio, Usuario usuario) {
        super(ventana, "Bienvenido, " + usuario.nombreCompleto(),
                fechaHoy() + "  ·  Rol: " + usuario.rol().nombre());
        this.servicio = servicio;

        // ---- zona derecha: resumen y variables ----
        JPanel derecha = new JPanel();
        derecha.setOpaque(false);
        derecha.setLayout(new BoxLayout(derecha, BoxLayout.Y_AXIS));
        derecha.add(seccion("Resumen del sistema"));
        JPanel fila = new JPanel(new GridLayout(1, 4, 14, 0));
        fila.setOpaque(false);
        fila.add(lecturas);
        fila.add(alertas);
        fila.add(nodos);
        fila.add(ultima);
        fila.setAlignmentX(Component.LEFT_ALIGNMENT);
        fila.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));
        fila.setPreferredSize(new Dimension(100, 96));
        derecha.add(fila);
        derecha.add(Box.createVerticalStrut(24));
        derecha.add(seccion("Variables monitoreadas"));
        variables.setAlignmentX(Component.LEFT_ALIGNMENT);
        variables.setMaximumSize(new Dimension(Integer.MAX_VALUE, 210));
        derecha.add(variables);
        derecha.add(Box.createVerticalGlue());

        add(derecha, BorderLayout.CENTER);
    }

    private static String fechaHoy() {
        String texto = java.time.LocalDate.now().format(
                DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM 'de' yyyy", new Locale("es", "EC")));
        return Character.toUpperCase(texto.charAt(0)) + texto.substring(1);
    }

    private static JLabel seccion(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(Tema.fuente(Font.BOLD, 15f));
        l.setForeground(Tema.TEXTO);
        l.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 2, 10, 0));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    @Override
    void alMostrar() {
        Tareas.ejecutar(this, () -> {
            LocalDateTime[] periodo = servicio.periodoGuardado();
            int cantidadNodos = servicio.nodos().size();
            java.util.List<FilaVariable> filas = new java.util.ArrayList<>();
            for (var v : servicio.variables()) {
                var u = servicio.umbral(v.id());
                filas.add(new FilaVariable(v.id(), v.nombre(), v.unidad(),
                        u.map(x -> x.minimo()).orElse(null), u.map(x -> x.maximo()).orElse(null)));
            }
            if (periodo[0] == null || periodo[1] == null) {
                return new Resumen(0, 0, cantidadNodos, null, filas);
            }
            DatosDashboard d = servicio.dashboard(periodo[0], periodo[1], null, 1, 1, 2);
            return new Resumen(d.totalLecturas(), d.totalAlertas(), cantidadNodos, periodo[1], filas);
        }, r -> {
            lecturas.valor(String.format(Locale.forLanguageTag("es-EC"), "%,d", r.lecturas()),
                    r.lecturas() == 0 ? "Aún no hay datos" : "En toda la base de datos");
            alertas.valor(String.valueOf(r.alertas()), r.alertas() == 0 ? "Todo dentro de los umbrales"
                    : "Fuera de los umbrales");
            nodos.valor(String.valueOf(r.nodos()), "Sensores activos");
            ultima.valor(r.ultima() == null ? "—" : r.ultima().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                    r.ultima() == null ? "Sin lecturas" : "a las " + r.ultima().format(
                            DateTimeFormatter.ofPattern("HH:mm:ss")));
            variables.datos(r.variables());
        });
    }

    // ---- componentes ----

    /** Tarjeta pequeña de resumen: icono de color, número grande y una línea de detalle. */
    private static final class Indicador extends JPanel {
        private final String titulo;
        private final Iconos.Tipo icono;
        private final Color color;
        private final Color fondo;
        private String valor = "…";
        private String detalle = " ";

        Indicador(String titulo, Iconos.Tipo icono, Color color, Color fondo) {
            this.titulo = titulo;
            this.icono = icono;
            this.color = color;
            this.fondo = fondo;
            setOpaque(false);
        }

        /** Devuelve la fuente más grande (hasta {@code base}) con la que el texto cabe en {@code ancho}. */
        private static Font ajustar(Graphics2D g, String texto, int estilo, float base, int ancho) {
            float tam = base;
            Font f = Tema.fuente(estilo, tam);
            while (tam > 9f && g.getFontMetrics(f).stringWidth(texto) > ancho) {
                tam -= 1f;
                f = Tema.fuente(estilo, tam);
            }
            return f;
        }

        void valor(String valor, String detalle) {
            this.valor = valor;
            this.detalle = detalle;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(Tema.BLANCO);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            g.setColor(Tema.BORDE);
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            g.setColor(fondo);
            g.fill(new Ellipse2D.Double(14, 26, 44, 44));
            Iconos.de(icono, 22, color).paintIcon(this, g, 25, 37);
            int x = 70;
            int ancho = getWidth() - x - 12;
            g.setColor(Tema.TEXTO_SUAVE);
            g.setFont(ajustar(g, titulo, Font.PLAIN, 12f, ancho));
            g.drawString(titulo, x, 29);
            g.setColor(Tema.TEXTO);
            g.setFont(ajustar(g, valor, Font.BOLD, 24f, ancho));
            g.drawString(valor, x, 57);
            g.setColor(Tema.TEXTO_SUAVE);
            g.setFont(ajustar(g, detalle, Font.PLAIN, 11f, ancho));
            g.drawString(detalle, x, 78);
            g.dispose();
        }
    }

    /** Tabla de las variables con el rango permitido (umbral) de cada una. */
    private static final class TarjetaVariables extends JPanel {
        private java.util.List<FilaVariable> filas = java.util.List.of();

        TarjetaVariables() {
            setOpaque(false);
            setPreferredSize(new Dimension(100, 210));
        }

        void datos(java.util.List<FilaVariable> filas) {
            this.filas = filas;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            g.setColor(Tema.BLANCO);
            g.fillRoundRect(0, 0, w - 1, 209, 12, 12);
            g.setColor(Tema.BORDE);
            g.drawRoundRect(0, 0, w - 1, 209, 12, 12);
            g.setFont(Tema.fuente(Font.BOLD, 11f));
            g.setColor(Tema.TEXTO_SUAVE);
            g.drawString("VARIABLE", 78, 26);
            String cab = "RANGO PERMITIDO";
            g.drawString(cab, w - 24 - g.getFontMetrics().stringWidth(cab), 26);
            int y = 38;
            for (FilaVariable f : filas) {
                g.setColor(Tema.BORDE);
                g.drawLine(16, y, w - 17, y);
                Color c = Paleta.variable(f.id());
                g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 38));
                g.fill(new Ellipse2D.Double(20, y + 10, 40, 40));
                g.setColor(c);
                g.fill(new Ellipse2D.Double(32, y + 22, 16, 16));
                g.setFont(Tema.fuente(Font.BOLD, 14f));
                g.setColor(Tema.TEXTO);
                g.drawString(f.nombre(), 78, y + 26);
                g.setFont(Tema.fuente(Font.PLAIN, 12f));
                g.setColor(Tema.TEXTO_SUAVE);
                g.drawString("Unidad: " + f.unidad(), 78, y + 44);
                String rango = f.minimo() == null || f.maximo() == null ? "Sin umbral definido"
                        : f.minimo().toPlainString().replace('.', ',') + "  a  "
                                + f.maximo().toPlainString().replace('.', ',') + " " + f.unidad();
                g.setFont(Tema.fuente(Font.BOLD, 14f));
                g.setColor(Tema.TEXTO);
                g.drawString(rango, w - 24 - g.getFontMetrics().stringWidth(rango), y + 36);
                y += 56;
            }
            g.dispose();
        }
    }
}
