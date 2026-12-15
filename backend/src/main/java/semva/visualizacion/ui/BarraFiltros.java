package semva.visualizacion.ui;

import semva.modelo.Nodo;
import semva.modelo.Variable;
import semva.visualizacion.Fechas;
import semva.visualizacion.FiltroConsulta;
import semva.visualizacion.ServicioVisualizacion;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.Component;
import java.awt.FlowLayout;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Barra con los filtros comunes: periodo (atajos o fechas escritas), variable y nodo.
 * Los atajos cuentan hacia atras desde la ultima lectura guardada, para que siempre haya datos.
 */
class BarraFiltros extends JPanel {

    enum ModoVariable { NINGUNA, OPCIONAL, OBLIGATORIA }

    private static final String TODO = "Todo el período guardado";
    private static final String HORA = "Última hora";
    private static final String DIA = "Últimas 24 horas";
    private static final String SEMANA = "Últimos 7 días";
    private static final String OTRO = "Personalizado";

    private final ServicioVisualizacion servicio;
    private final ModoVariable modoVariable;
    private final JComboBox<String> atajos = new JComboBox<>(new String[] {TODO, HORA, DIA, SEMANA, OTRO});
    private final JTextField desde = new JTextField(13);
    private final JTextField hasta = new JTextField(13);
    private final JComboBox<Item<Integer>> variable = new JComboBox<>();
    private final JComboBox<Item<Integer>> nodo = new JComboBox<>();
    private boolean cambiandoAtajo;

    BarraFiltros(ServicioVisualizacion servicio, ModoVariable modoVariable) {
        super(new FlowLayout(FlowLayout.LEFT, 8, 4));
        this.servicio = servicio;
        this.modoVariable = modoVariable;
        add(new JLabel("Período:"));
        add(atajos);
        add(new JLabel("Desde:"));
        add(desde);
        add(new JLabel("Hasta:"));
        add(hasta);
        if (modoVariable != ModoVariable.NINGUNA) {
            add(new JLabel("Variable:"));
            add(variable);
        }
        add(new JLabel("Nodo:"));
        add(nodo);
        desde.setToolTipText("Formato: aaaa-mm-dd o aaaa-mm-dd hh:mm");
        hasta.setToolTipText("Formato: aaaa-mm-dd o aaaa-mm-dd hh:mm");
        atajos.addActionListener(e -> aplicarAtajo());
        var alEscribir = new java.awt.event.KeyAdapter() {
            @Override
            public void keyTyped(java.awt.event.KeyEvent e) {
                if (!cambiandoAtajo) {
                    atajos.setSelectedItem(OTRO);
                }
            }
        };
        desde.addKeyListener(alEscribir);
        hasta.addKeyListener(alEscribir);
    }

    /** Agrega un control (por ejemplo el boton de la accion) al final de la barra. */
    void agregar(Component c) {
        add(c);
    }

    /** Vuelve a leer variables, nodos y el periodo guardado desde la base de datos. */
    void recargar() {
        Item<Integer> variableActual = (Item<Integer>) variable.getSelectedItem();
        Item<Integer> nodoActual = (Item<Integer>) nodo.getSelectedItem();
        List<Variable> variables = servicio.variables();
        List<Nodo> nodos = servicio.nodos();
        variable.removeAllItems();
        if (modoVariable == ModoVariable.OPCIONAL) {
            variable.addItem(new Item<>(null, "Todas las variables"));
        }
        for (Variable v : variables) {
            variable.addItem(new Item<>(v.id(), v.nombre() + " (" + v.unidad() + ")"));
        }
        nodo.removeAllItems();
        nodo.addItem(new Item<>(null, "Todos los nodos"));
        for (Nodo n : nodos) {
            nodo.addItem(new Item<>(n.id(), n.nombre()));
        }
        seleccionar(variable, variableActual);
        seleccionar(nodo, nodoActual);
        if (desde.getText().isBlank() || !OTRO.equals(atajos.getSelectedItem())) {
            aplicarAtajo();
        }
    }

    private static void seleccionar(JComboBox<Item<Integer>> combo, Item<Integer> anterior) {
        if (anterior == null) {
            return;
        }
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (java.util.Objects.equals(combo.getItemAt(i).valor(), anterior.valor())) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    private void aplicarAtajo() {
        String a = (String) atajos.getSelectedItem();
        if (OTRO.equals(a)) {
            return;
        }
        LocalDateTime[] periodo = servicio.periodoPorDefecto();
        LocalDateTime fin = periodo[1];
        LocalDateTime inicio = switch (a) {
            case HORA -> fin.minusHours(1);
            case DIA -> fin.minusHours(24);
            case SEMANA -> fin.minusDays(7);
            default -> periodo[0];
        };
        cambiandoAtajo = true;
        desde.setText(Fechas.texto(inicio));
        hasta.setText(Fechas.texto(fin));
        cambiandoAtajo = false;
    }

    /** Filtro elegido. Lanza IllegalArgumentException con un mensaje claro si las fechas estan mal. */
    FiltroConsulta filtro() {
        LocalDateTime d = Fechas.leer(desde.getText(), false, "Desde");
        LocalDateTime h = Fechas.leer(hasta.getText(), true, "Hasta");
        return new FiltroConsulta(d, h, idVariable(), idNodo());
    }

    Integer idVariable() {
        Item<Integer> i = (Item<Integer>) variable.getSelectedItem();
        return modoVariable == ModoVariable.NINGUNA || i == null ? null : i.valor();
    }

    Integer idNodo() {
        Item<Integer> i = (Item<Integer>) nodo.getSelectedItem();
        return i == null ? null : i.valor();
    }
}
