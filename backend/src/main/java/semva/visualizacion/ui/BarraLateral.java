package semva.visualizacion.ui;

import semva.modelo.Rol;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Menú lateral fijo (siempre visible): una fila por pantalla, la actual resaltada en verde.
 * Las opciones que el rol no permite aparecen bloqueadas con un candado.
 */
final class BarraLateral extends JPanel {

    private enum Icono { INICIO, REGISTRAR, UMBRAL, CONSULTA, REPORTE, DASHBOARD }

    private final Map<String, Fila> filas = new LinkedHashMap<>();

    BarraLateral(Rol rol, Consumer<String> alElegir) {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(Tema.BLANCO);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, Tema.BORDE),
                BorderFactory.createEmptyBorder(18, 14, 18, 14)));
        setPreferredSize(new Dimension(248, 100));

        JLabel etiqueta = new JLabel("MENÚ");
        etiqueta.setFont(Tema.fuente(Font.BOLD, 11f));
        etiqueta.setForeground(Tema.TEXTO_SUAVE);
        etiqueta.setBorder(BorderFactory.createEmptyBorder(0, 12, 10, 0));
        etiqueta.setAlignmentX(Component.LEFT_ALIGNMENT);
        add(etiqueta);

        agregar(VentanaPrincipal.MENU, Icono.INICIO, "Inicio", true, "", alElegir);
        agregar(VentanaPrincipal.REGISTRAR, Icono.REGISTRAR, "Registrar lectura", rol.puedeRegistrarLecturas(),
                "Disponible para Administrador y Técnico", alElegir);
        agregar(VentanaPrincipal.UMBRAL, Icono.UMBRAL, "Configurar umbral", rol.puedeConfigurarUmbrales(),
                "Disponible solo para Administrador", alElegir);
        agregar(VentanaPrincipal.CONSULTA, Icono.CONSULTA, "Consultar lecturas", true, "", alElegir);
        agregar(VentanaPrincipal.REPORTE, Icono.REPORTE, "Reporte", true, "", alElegir);
        agregar(VentanaPrincipal.DASHBOARD, Icono.DASHBOARD, "Dashboard", true, "", alElegir);
        add(Box.createVerticalGlue());
    }

    private void agregar(String clave, Icono icono, String titulo, boolean permitido, String restriccion,
                         Consumer<String> alElegir) {
        Fila f = new Fila(icono, titulo);
        f.addActionListener(e -> alElegir.accept(clave));
        if (!permitido) {
            f.setBloqueada(restriccion);
        }
        filas.put(clave, f);
        add(f);
        add(Box.createVerticalStrut(4));
    }

    /** Resalta la fila de la pantalla que se está mostrando. */
    void seleccionar(String clave) {
        filas.forEach((k, f) -> f.activa(k.equals(clave)));
    }

    private static final class Fila extends JButton {
        private final Icono icono;
        private final String titulo;
        private boolean activa;
        private boolean bloqueada;

        Fila(Icono icono, String titulo) {
            this.icono = icono;
            this.titulo = titulo;
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setPreferredSize(new Dimension(220, 46));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            getAccessibleContext().setAccessibleName(titulo);
        }

        void activa(boolean valor) {
            activa = valor;
            repaint();
        }

        void setBloqueada(String restriccion) {
            bloqueada = true;
            setEnabled(false);
            setToolTipText(restriccion);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            boolean encima = !bloqueada && !activa && (getModel().isRollover() || hasFocus());
            if (activa) {
                g.setColor(Tema.VERDE);
                g.fill(new RoundRectangle2D.Double(0, 0, w, h, 12, 12));
            } else if (encima) {
                g.setColor(Tema.VERDE_FONDO);
                g.fill(new RoundRectangle2D.Double(0, 0, w, h, 12, 12));
            }
            Color tinte = activa ? Tema.BLANCO : bloqueada ? new Color(0xA0AEC0) : encima ? Tema.VERDE
                    : Tema.TEXTO_SUAVE;
            dibujarIcono(g, icono, 30, h / 2, tinte);

            g.setFont(Tema.fuente(activa ? Font.BOLD : Font.PLAIN, 14f));
            g.setColor(activa ? Tema.BLANCO : bloqueada ? new Color(0xA0AEC0) : Tema.TEXTO);
            var fm = g.getFontMetrics();
            g.drawString(titulo, 54, (h - fm.getHeight()) / 2 + fm.getAscent());
            if (bloqueada) {
                Iconos.de(Iconos.Tipo.CANDADO, 16, new Color(0x94A3B8)).paintIcon(this, g, w - 30, (h - 16) / 2);
            }
            g.dispose();
        }
    }

    /** Dibuja cada icono con trazos simples, centrado en (cx, cy). */
    private static void dibujarIcono(Graphics2D g0, Icono icono, int cx, int cy, Color color) {
        Graphics2D g = (Graphics2D) g0.create();
        g.translate(cx, cy);
        g.scale(0.85, 0.85);
        g.setColor(color);
        g.setStroke(new BasicStroke(2.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (icono) {
            case INICIO -> {
                Path2D casa = new Path2D.Double();
                casa.moveTo(-11, -1);
                casa.lineTo(0, -11);
                casa.lineTo(11, -1);
                g.draw(casa);
                Path2D cuerpo = new Path2D.Double();
                cuerpo.moveTo(-8, -3);
                cuerpo.lineTo(-8, 10);
                cuerpo.lineTo(8, 10);
                cuerpo.lineTo(8, -3);
                g.draw(cuerpo);
                g.draw(new Line2D.Double(-3, 10, -3, 3));
                g.draw(new Line2D.Double(-3, 3, 3, 3));
                g.draw(new Line2D.Double(3, 3, 3, 10));
            }
            case REGISTRAR -> {
                g.draw(new Line2D.Double(0, -10, 0, 10));
                g.draw(new Line2D.Double(-10, 0, 10, 0));
            }
            case UMBRAL -> {
                double[] y = {-9, 0, 9};
                double[] perilla = {-5, 5, -2};
                for (int i = 0; i < 3; i++) {
                    g.draw(new Line2D.Double(-11, y[i], 11, y[i]));
                    g.setColor(Tema.BLANCO);
                    g.fill(new Ellipse2D.Double(perilla[i] - 3.5, y[i] - 3.5, 7, 7));
                    g.setColor(color);
                    g.draw(new Ellipse2D.Double(perilla[i] - 3.5, y[i] - 3.5, 7, 7));
                }
            }
            case CONSULTA -> {
                g.draw(new Ellipse2D.Double(-10, -11, 17, 17));
                g.draw(new Line2D.Double(4, 5, 11, 12));
            }
            case REPORTE -> {
                g.draw(new RoundRectangle2D.Double(-9, -12, 18, 24, 4, 4));
                g.draw(new Line2D.Double(-4, -4, 4, -4));
                g.draw(new Line2D.Double(-4, 1, 4, 1));
                g.draw(new Line2D.Double(-4, 6, 1, 6));
            }
            case DASHBOARD -> {
                g.fill(new RoundRectangle2D.Double(-11, 1, 6, 10, 2, 2));
                g.fill(new RoundRectangle2D.Double(-3, -6, 6, 17, 2, 2));
                g.fill(new RoundRectangle2D.Double(5, -11, 6, 22, 2, 2));
            }
        }
        g.dispose();
    }
}
