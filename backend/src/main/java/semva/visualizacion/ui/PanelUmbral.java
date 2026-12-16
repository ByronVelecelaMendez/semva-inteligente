package semva.visualizacion.ui;

import semva.modelo.Umbral;
import semva.modelo.Variable;
import semva.visualizacion.ServicioVisualizacion;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/** Opcion "umbral" del menu: define el minimo y el maximo permitidos de cada variable. */
class PanelUmbral extends Pantalla {

    private final ServicioVisualizacion servicio;
    private final JComboBox<Item<Variable>> variable = new JComboBox<>();
    private final JLabel actual = new JLabel(" ");
    private final JTextField minimo = new JTextField(10);
    private final JTextField maximo = new JTextField(10);
    private final JLabel resultado = new JLabel(" ");

    PanelUmbral(VentanaPrincipal ventana, ServicioVisualizacion servicio) {
        super(ventana, "Configurar umbral", "Valores mínimo y máximo normales; fuera de ellos se genera una alerta");
        this.servicio = servicio;
        JPanel f = Tema.tarjeta(new GridBagLayout(), 28);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(8, 8, 8, 8);
        c.anchor = GridBagConstraints.WEST;
        variable.setPreferredSize(new java.awt.Dimension(260, 32));
        minimo.setPreferredSize(new java.awt.Dimension(260, 32));
        maximo.setPreferredSize(new java.awt.Dimension(260, 32));
        actual.setFont(Tema.fuente(java.awt.Font.BOLD, 14f));
        fila(f, c, 0, "Variable:", variable);
        fila(f, c, 1, "Umbral actual:", actual);
        fila(f, c, 2, "Nuevo mínimo:", minimo);
        fila(f, c, 3, "Nuevo máximo:", maximo);
        JButton guardar = Tema.primario("Guardar umbral");
        guardar.addActionListener(e -> guardar());
        c.gridx = 1;
        c.gridy = 4;
        f.add(guardar, c);
        c.gridy = 5;
        f.add(resultado, c);
        JPanel envoltura = new JPanel(new GridBagLayout());
        envoltura.setOpaque(false);
        GridBagConstraints arriba = new GridBagConstraints();
        arriba.anchor = GridBagConstraints.NORTH;
        arriba.weighty = 1;
        arriba.insets = new Insets(16, 0, 0, 0);
        envoltura.add(f, arriba);
        add(envoltura, BorderLayout.CENTER);
        variable.addActionListener(e -> mostrarActual());
    }

    private static void fila(JPanel p, GridBagConstraints c, int y, String texto, java.awt.Component campo) {
        c.gridx = 0;
        c.gridy = y;
        p.add(Tema.etiquetaCampo(texto), c);
        c.gridx = 1;
        p.add(campo, c);
    }

    @Override
    void alMostrar() {
        List<Variable> variables = servicio.variables();
        variable.removeAllItems();
        for (Variable v : variables) {
            variable.addItem(new Item<>(v, v.nombre() + " (" + v.unidad() + ")"));
        }
        resultado.setText(" ");
        mostrarActual();
    }

    @SuppressWarnings("unchecked")
    private void mostrarActual() {
        Item<Variable> i = (Item<Variable>) variable.getSelectedItem();
        if (i == null) {
            actual.setText(" ");
            return;
        }
        Optional<Umbral> u = servicio.umbral(i.valor().id());
        actual.setText(u.map(x -> "mínimo " + x.minimo().toPlainString() + " · máximo " + x.maximo().toPlainString()
                + " " + i.valor().unidad()).orElse("sin umbral definido"));
        u.ifPresent(x -> {
            minimo.setText(x.minimo().toPlainString());
            maximo.setText(x.maximo().toPlainString());
        });
    }

    @SuppressWarnings("unchecked")
    private void guardar() {
        Item<Variable> i = (Item<Variable>) variable.getSelectedItem();
        if (i == null) {
            return;
        }
        BigDecimal min;
        BigDecimal max;
        try {
            min = new BigDecimal(minimo.getText().trim().replace(',', '.'));
            max = new BigDecimal(maximo.getText().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            mostrar(false, "El mínimo y el máximo deben ser números.");
            return;
        }
        if (min.compareTo(max) >= 0) {
            mostrar(false, "El mínimo debe ser menor que el máximo.");
            return;
        }
        Tareas.ejecutar(this, () -> servicio.guardarUmbral(i.valor().id(), min, max), u -> {
            mostrar(true, "Umbral guardado para " + i.valor().nombre() + ".");
            mostrarActual();
        });
    }

    private void mostrar(boolean bien, String texto) {
        resultado.setForeground(bien ? Tema.VERDE : Tema.ROJO);
        resultado.setText((bien ? "✔ " : "✖ ") + texto);
    }
}
