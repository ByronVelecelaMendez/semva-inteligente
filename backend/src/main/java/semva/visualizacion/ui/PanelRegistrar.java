package semva.visualizacion.ui;

import semva.modelo.Nodo;
import semva.modelo.Variable;
import semva.visualizacion.Fechas;
import semva.visualizacion.RegistroLectura;
import semva.visualizacion.ResultadoRegistro;
import semva.visualizacion.ServicioVisualizacion;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Opcion "registrar" del menu: guarda una lectura manual y avisa si genera alerta. */
class PanelRegistrar extends Pantalla {

    private final ServicioVisualizacion servicio;
    private final RegistroLectura registro;
    private final JComboBox<Item<Integer>> nodo = new JComboBox<>();
    private final JComboBox<Item<Integer>> variable = new JComboBox<>();
    private final JTextField valor = new JTextField(12);
    private final JTextField fecha = new JTextField(16);
    private final JLabel resultado = new JLabel(" ");

    PanelRegistrar(VentanaPrincipal ventana, ServicioVisualizacion servicio, RegistroLectura registro) {
        super(ventana, "Registrar lectura", "Guarda una lectura de un nodo y revisa si pasó el umbral");
        this.servicio = servicio;
        this.registro = registro;
        JPanel formulario = new JPanel(new GridBagLayout());
        formulario.setBorder(BorderFactory.createEmptyBorder(24, 40, 0, 0));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.anchor = GridBagConstraints.WEST;
        fila(formulario, c, 0, "Nodo:", nodo);
        fila(formulario, c, 1, "Variable:", variable);
        fila(formulario, c, 2, "Valor:", valor);
        JButton ahora = new JButton("Ahora");
        ahora.addActionListener(e -> fecha.setText(Fechas.texto(LocalDateTime.now())));
        JPanel panelFecha = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));
        panelFecha.add(fecha);
        panelFecha.add(ahora);
        fila(formulario, c, 3, "Fecha y hora:", panelFecha);
        JButton guardar = new JButton("Guardar lectura");
        guardar.addActionListener(e -> guardar());
        c.gridx = 1;
        c.gridy = 4;
        formulario.add(guardar, c);
        c.gridy = 5;
        formulario.add(resultado, c);
        JPanel envoltura = new JPanel(new BorderLayout());
        envoltura.add(formulario, BorderLayout.NORTH);
        add(envoltura, BorderLayout.CENTER);
    }

    private static void fila(JPanel p, GridBagConstraints c, int y, String texto, java.awt.Component campo) {
        c.gridx = 0;
        c.gridy = y;
        p.add(new JLabel(texto), c);
        c.gridx = 1;
        p.add(campo, c);
    }

    @Override
    void alMostrar() {
        nodo.removeAllItems();
        for (Nodo n : servicio.nodos()) {
            nodo.addItem(new Item<>(n.id(), n.nombre()));
        }
        variable.removeAllItems();
        for (Variable v : servicio.variables()) {
            variable.addItem(new Item<>(v.id(), v.nombre() + " (" + v.unidad() + ")"));
        }
        fecha.setText(Fechas.texto(LocalDateTime.now()));
        resultado.setText(" ");
    }

    private void guardar() {
        BigDecimal v;
        try {
            v = new BigDecimal(valor.getText().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            mostrar(false, "El valor debe ser un número, por ejemplo 27,5.");
            return;
        }
        LocalDateTime cuando;
        try {
            cuando = Fechas.leer(fecha.getText(), false, "Fecha y hora");
        } catch (IllegalArgumentException e) {
            mostrar(false, e.getMessage());
            return;
        }
        Item<Integer> n = (Item<Integer>) nodo.getSelectedItem();
        Item<Integer> var = (Item<Integer>) variable.getSelectedItem();
        Tareas.ejecutar(this,
                () -> registro.registrar(n == null ? null : n.valor(), var == null ? null : var.valor(), v, cuando),
                (ResultadoRegistro r) -> {
                    boolean bien = r.estado() == ResultadoRegistro.Estado.GUARDADA;
                    mostrar(bien, r.mensaje());
                    if (bien) {
                        valor.setText("");
                    }
                });
    }

    private void mostrar(boolean bien, String texto) {
        resultado.setForeground(bien ? new Color(0x007a3d) : new Color(0xc62828));
        resultado.setText("<html><div style='width:520px'>" + (bien ? "✔ " : "✖ ") + texto + "</div></html>");
    }
}
