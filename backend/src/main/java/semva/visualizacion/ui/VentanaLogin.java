package semva.visualizacion.ui;

import semva.almacenamiento.AlmacenamientoException;
import semva.almacenamiento.UsuarioRepositorio;
import semva.modelo.Usuario;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.util.function.Consumer;
import java.util.prefs.Preferences;

/**
 * Pantalla de inicio de sesión: panel verde con el logo a la izquierda y el formulario a la derecha.
 * Estados: normal, campo enfocado, campos vacíos, credenciales incorrectas, verificando, cuenta bloqueada
 * temporalmente (5 intentos fallidos) y contraseña visible.
 */
public class VentanaLogin extends JFrame {

    static final int INTENTOS_MAXIMOS = 5;
    static final int MINUTOS_BLOQUEO = 5;
    private static final String CLAVE_USUARIO = "usuario_recordado";

    private final UsuarioRepositorio usuarios;
    private final Consumer<Usuario> alEntrar;
    private final Preferences preferencias = Preferences.userNodeForPackage(VentanaLogin.class);

    private final CampoIcono campoUsuario;
    private final CampoIcono campoClave;
    private final JTextField usuario = new JTextField();
    private final JPasswordField clave = new JPasswordField();
    private final JCheckBox recordar = new JCheckBox("Recordar usuario");
    private final JButton entrar = Tema.primario("Iniciar sesión");
    private final Aviso aviso = new Aviso();
    private int intentos;
    private boolean bloqueada;

    public VentanaLogin(UsuarioRepositorio usuarios, Consumer<Usuario> alEntrar) {
        super("SEMVA Inteligente · Iniciar sesión");
        this.usuarios = usuarios;
        this.alEntrar = alEntrar;
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        usuario.putClientProperty(CampoUI.PLANO, true);
        clave.putClientProperty(CampoUI.PLANO, true);
        campoUsuario = new CampoIcono(Iconos.Tipo.USUARIO, usuario, null);
        JButton ver = Tema.boton("", Tema.Estilo.ICONO);
        ver.setIcon(Iconos.de(Iconos.Tipo.OJO, 20, Tema.TEXTO_SUAVE));
        ver.setToolTipText("Mostrar u ocultar la contraseña");
        ver.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        campoClave = new CampoIcono(Iconos.Tipo.CANDADO, clave, ver);
        char ocultar = clave.getEchoChar();
        ver.addActionListener(e -> {
            boolean visible = clave.getEchoChar() == 0;
            clave.setEchoChar(visible ? ocultar : (char) 0);
            ver.setIcon(Iconos.de(visible ? Iconos.Tipo.OJO : Iconos.Tipo.OJO_TACHADO, 20, Tema.TEXTO_SUAVE));
        });

        JPanel contenido = new JPanel(new BorderLayout());
        contenido.add(crearPanelMarca(), BorderLayout.WEST);
        contenido.add(crearFormulario(), BorderLayout.CENTER);
        setContentPane(contenido);

        String guardado = preferencias.get(CLAVE_USUARIO, "");
        usuario.setText(guardado);
        recordar.setSelected(!guardado.isEmpty());
        entrar.addActionListener(e -> intentarEntrar());
        getRootPane().setDefaultButton(entrar);

        setIconImages(Tema.iconosVentana());
        setSize(960, 620);
        setMinimumSize(new Dimension(820, 560));
        setLocationRelativeTo(null);
    }

    @Override
    public void setVisible(boolean visible) {
        super.setVisible(visible);
        if (visible) {
            (usuario.getText().isEmpty() ? usuario : clave).requestFocusInWindow();
        }
    }

    // ---- diseño ----

    private JComponent crearPanelMarca() {
        JPanel marca = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setPaint(new GradientPaint(0, 0, new Color(0xF4FAF5), 0, getHeight(), new Color(0xD9EDDD)));
                g.fillRect(0, 0, getWidth(), getHeight());
                g.setColor(Tema.HOJA);
                g.fillRect(getWidth() - 4, 0, 4, getHeight());
                g.dispose();
            }
        };
        marca.setPreferredSize(new Dimension(380, 100));
        marca.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        marca.add(new LogoVista(340, 0, false));
        return marca;
    }

    private JComponent crearFormulario() {
        JPanel derecha = new JPanel(new GridBagLayout());
        derecha.setBackground(Tema.BLANCO);
        JPanel f = new JPanel();
        f.setOpaque(false);
        f.setLayout(new BoxLayout(f, BoxLayout.Y_AXIS));
        f.setPreferredSize(new Dimension(360, 460));

        JLabel titulo = new JLabel("Iniciar sesión", JLabel.CENTER);
        titulo.setFont(Tema.fuente(Font.BOLD, 28f));
        titulo.setForeground(Tema.TEXTO);
        JLabel sub = new JLabel("Ingresa para monitorear tus cultivos", JLabel.CENTER);
        sub.setFont(Tema.fuente(Font.PLAIN, 14f));
        sub.setForeground(Tema.TEXTO_SUAVE);
        alinear(titulo);
        alinear(sub);
        f.add(titulo);
        f.add(Box.createVerticalStrut(4));
        f.add(sub);
        f.add(Box.createVerticalStrut(18));
        f.add(aviso);
        f.add(Box.createVerticalStrut(10));
        f.add(campoUsuario);
        f.add(Box.createVerticalStrut(12));
        f.add(campoClave);
        f.add(Box.createVerticalStrut(10));

        recordar.setOpaque(false);
        recordar.setFont(Tema.fuente(Font.PLAIN, 13f));
        recordar.setForeground(Tema.TEXTO_SUAVE);
        recordar.setIcon(new IconoCasilla(false));
        recordar.setSelectedIcon(new IconoCasilla(true));
        recordar.setFocusPainted(false);
        recordar.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        recordar.setAlignmentX(Component.LEFT_ALIGNMENT);
        f.add(recordar);
        f.add(Box.createVerticalStrut(14));

        entrar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        entrar.setPreferredSize(new Dimension(360, 44));
        entrar.setFont(Tema.fuente(Font.BOLD, 14f));
        entrar.setAlignmentX(Component.LEFT_ALIGNMENT);
        f.add(entrar);
        f.add(Box.createVerticalStrut(12));

        JButton olvide = Tema.boton("¿Olvidaste tu contraseña?", Tema.Estilo.ICONO);
        olvide.setFont(Tema.fuente(Font.BOLD, 13f));
        olvide.putClientProperty("semva.enlace", true);
        olvide.setAlignmentX(Component.LEFT_ALIGNMENT);
        olvide.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        olvide.addActionListener(e -> JOptionPane.showMessageDialog(this,
                "Comunícate con el administrador del sistema para restablecer tu contraseña.",
                "Contraseña olvidada", JOptionPane.INFORMATION_MESSAGE));
        f.add(olvide);

        derecha.add(f);
        return derecha;
    }

    private static void alinear(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
    }

    // ---- lógica ----

    private void intentarEntrar() {
        if (bloqueada) {
            return;
        }
        limpiarMarcas();
        String nombre = usuario.getText().trim();
        char[] contrasena = clave.getPassword();
        if (nombre.isEmpty() || contrasena.length == 0) {
            Aviso.Tipo.AVISO.mostrar(aviso, "Completa usuario y contraseña");
            if (nombre.isEmpty()) {
                usuario.putClientProperty(CampoUI.AVISO, true);
            }
            if (contrasena.length == 0) {
                clave.putClientProperty(CampoUI.AVISO, true);
            }
            campoUsuario.repaint();
            campoClave.repaint();
            return;
        }
        aviso.ocultar();
        ponerCargando(true);
        new SwingWorker<java.util.Optional<Usuario>, Void>() {
            @Override
            protected java.util.Optional<Usuario> doInBackground() {
                return usuarios.autenticar(nombre, contrasena);
            }

            @Override
            protected void done() {
                ponerCargando(false);
                try {
                    java.util.Optional<Usuario> r = get();
                    if (r.isPresent()) {
                        entrarCon(r.get(), nombre);
                    } else {
                        fallar();
                    }
                } catch (java.util.concurrent.ExecutionException e) {
                    Throwable causa = e.getCause() == null ? e : e.getCause();
                    Aviso.Tipo.ERROR.mostrar(aviso, causa instanceof AlmacenamientoException
                            ? "No se pudo conectar con la base de datos" : "Ocurrió un error inesperado");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void entrarCon(Usuario u, String nombre) {
        if (recordar.isSelected()) {
            preferencias.put(CLAVE_USUARIO, nombre);
        } else {
            preferencias.remove(CLAVE_USUARIO);
        }
        dispose();
        alEntrar.accept(u);
    }

    private void fallar() {
        intentos++;
        clave.setText("");
        if (intentos >= INTENTOS_MAXIMOS) {
            bloquear();
            return;
        }
        Aviso.Tipo.ERROR.mostrar(aviso, "Usuario o contraseña incorrectos");
        usuario.putClientProperty(CampoUI.ERROR, true);
        clave.putClientProperty(CampoUI.ERROR, true);
        campoUsuario.repaint();
        campoClave.repaint();
        clave.requestFocusInWindow();
    }

    private void bloquear() {
        bloqueada = true;
        Aviso.Tipo.BLOQUEO.mostrar(aviso, "Demasiados intentos. Intenta de nuevo en " + MINUTOS_BLOQUEO + " minutos");
        usuario.setEnabled(false);
        clave.setEnabled(false);
        recordar.setEnabled(false);
        entrar.setEnabled(false);
        Timer t = new Timer(MINUTOS_BLOQUEO * 60_000, e -> {
            bloqueada = false;
            intentos = 0;
            usuario.setEnabled(true);
            clave.setEnabled(true);
            recordar.setEnabled(true);
            entrar.setEnabled(true);
            aviso.ocultar();
        });
        t.setRepeats(false);
        t.start();
    }

    private void ponerCargando(boolean cargando) {
        usuario.setEnabled(!cargando);
        clave.setEnabled(!cargando);
        recordar.setEnabled(!cargando);
        entrar.setEnabled(!cargando && !bloqueada);
        entrar.setText(cargando ? "Verificando..." : "Iniciar sesión");
    }

    private void limpiarMarcas() {
        for (JComponent c : new JComponent[] {usuario, clave}) {
            c.putClientProperty(CampoUI.ERROR, null);
            c.putClientProperty(CampoUI.AVISO, null);
        }
        campoUsuario.repaint();
        campoClave.repaint();
    }

    // ---- componentes ----

    /** Campo con un icono a la izquierda y, si se pide, un botón a la derecha (ver contraseña). */
    private static final class CampoIcono extends JPanel {
        private final JTextField campo;

        CampoIcono(Iconos.Tipo tipo, JTextField campo, JButton derecha) {
            super(new BorderLayout(8, 0));
            this.campo = campo;
            setOpaque(false);
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
            setPreferredSize(new Dimension(360, 46));
            setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 8));
            campo.setBorder(BorderFactory.createEmptyBorder());
            campo.setFont(Tema.fuente(Font.PLAIN, 14f));
            add(new JLabel(Iconos.de(tipo, 20, Tema.TEXTO)), BorderLayout.WEST);
            add(campo, BorderLayout.CENTER);
            if (derecha != null) {
                add(derecha, BorderLayout.EAST);
            }
            campo.addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            boolean error = Boolean.TRUE.equals(campo.getClientProperty(CampoUI.ERROR));
            boolean avisoCampo = Boolean.TRUE.equals(campo.getClientProperty(CampoUI.AVISO));
            boolean foco = campo.hasFocus();
            g.setColor(campo.isEnabled() ? Tema.BLANCO : Tema.FILA_ALTERNA);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, Tema.RADIO, Tema.RADIO);
            g.setColor(error ? Tema.ROJO : avisoCampo ? new Color(0xF9A825) : foco ? Tema.VERDE : Tema.BORDE);
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, Tema.RADIO, Tema.RADIO);
            if (foco || error || avisoCampo) {
                g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, Tema.RADIO - 2, Tema.RADIO - 2);
            }
            g.dispose();
        }
    }

    /** Cuadro de mensaje (advertencia, error o bloqueo) con icono; ocupa siempre el mismo alto. */
    static final class Aviso extends JPanel {
        enum Tipo {
            AVISO(new Color(0xFFF8E1), new Color(0xF9A825), Iconos.Tipo.ADVERTENCIA),
            ERROR(new Color(0xFFEBEE), Tema.ROJO, Iconos.Tipo.ERROR),
            BLOQUEO(new Color(0xFFEBEE), Tema.ROJO, Iconos.Tipo.CANDADO);

            private final Color fondo;
            private final Color color;
            private final Iconos.Tipo icono;

            Tipo(Color fondo, Color color, Iconos.Tipo icono) {
                this.fondo = fondo;
                this.color = color;
                this.icono = icono;
            }

            void mostrar(Aviso a, String texto) {
                a.mostrar(this, texto);
            }
        }

        private final JLabel texto = new JLabel(" ");
        private final JLabel icono = new JLabel();
        private Color fondo;
        private boolean visibleAviso;

        Aviso() {
            super(new BorderLayout(10, 0));
            setOpaque(false);
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setPreferredSize(new Dimension(360, 52));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
            setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
            texto.setFont(Tema.fuente(Font.BOLD, 13f));
            texto.setForeground(Tema.TEXTO);
            add(icono, BorderLayout.WEST);
            add(texto, BorderLayout.CENTER);
            ocultar();
        }

        void mostrar(Tipo tipo, String mensaje) {
            fondo = tipo.fondo;
            icono.setIcon(Iconos.de(tipo.icono, 22, tipo.color));
            texto.setText("<html>" + mensaje + "</html>");
            visibleAviso = true;
            repaint();
        }

        void ocultar() {
            visibleAviso = false;
            icono.setIcon(null);
            texto.setText(" ");
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            if (!visibleAviso) {
                return;
            }
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(fondo);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, Tema.RADIO, Tema.RADIO);
            g.dispose();
        }
    }

    /** Casilla cuadrada con esquinas redondeadas; verde con una marca si está activa. */
    private static final class IconoCasilla implements Icon {
        private final boolean marcada;

        IconoCasilla(boolean marcada) {
            this.marcada = marcada;
        }

        @Override
        public void paintIcon(Component c, Graphics g0, int x, int y) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(marcada ? Tema.VERDE : Tema.BLANCO);
            g.fillRoundRect(x, y, 17, 17, 5, 5);
            g.setColor(marcada ? Tema.VERDE : new Color(0x94A3B8));
            g.drawRoundRect(x, y, 17, 17, 5, 5);
            if (marcada) {
                g.setColor(Tema.BLANCO);
                g.setStroke(new java.awt.BasicStroke(2.2f, java.awt.BasicStroke.CAP_ROUND,
                        java.awt.BasicStroke.JOIN_ROUND));
                g.drawLine(x + 4, y + 9, x + 7, y + 12);
                g.drawLine(x + 7, y + 12, x + 13, y + 5);
            }
            g.dispose();
        }

        @Override
        public int getIconWidth() {
            return 19;
        }

        @Override
        public int getIconHeight() {
            return 19;
        }
    }
}
