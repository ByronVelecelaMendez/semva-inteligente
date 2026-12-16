package semva.visualizacion.ui;

import semva.modelo.Nodo;
import semva.modelo.Variable;
import semva.visualizacion.Fechas;
import semva.visualizacion.FiltroConsulta;
import semva.visualizacion.ServicioVisualizacion;

import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Barra con los filtros comunes: periodo (atajos o fechas escritas), variable y nodo.
 * Los atajos cuentan hacia atras desde la ultima lectura guardada, para que siempre haya datos.
 */
@SuppressWarnings("unchecked")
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
    private int columna;

    BarraFiltros(ServicioVisualizacion servicio, ModoVariable modoVariable) {
        super(new GridBagLayout());
        this.servicio = servicio;
        this.modoVariable = modoVariable;
        setOpaque(false);
        setBorder(Tema.bordeTarjeta(10));
        atajos.setPreferredSize(new java.awt.Dimension(185, 32));
        desde.setPreferredSize(new java.awt.Dimension(135, 32));
        hasta.setPreferredSize(new java.awt.Dimension(135, 32));
        variable.setPreferredSize(new java.awt.Dimension(150, 32));
        nodo.setPreferredSize(new java.awt.Dimension(120, 32));
        desde.setFont(Tema.fuente(java.awt.Font.PLAIN, 13f));
        hasta.setFont(Tema.fuente(java.awt.Font.PLAIN, 13f));
        poner(campo("Período", atajos), 1.0);
        poner(campo("Desde", desde), 0);
        poner(campo("Hasta", hasta), 0);
        if (modoVariable != ModoVariable.NINGUNA) {
            poner(campo("Variable", variable), 1.0);
        }
        poner(campo("Nodo", nodo), 1.0);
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

    @Override
    protected void paintComponent(java.awt.Graphics g0) {
        java.awt.Graphics2D g = (java.awt.Graphics2D) g0.create();
        g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Tema.BLANCO);
        g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, Tema.RADIO, Tema.RADIO);
        g.dispose();
        super.paintComponent(g0);
    }

    /** Pone un campo en la fila; los pesos reparten el ancho disponible para que nada se corte. */
    private void poner(JPanel campo, double peso) {
        GridBagConstraints k = new GridBagConstraints();
        k.gridx = columna++;
        k.weightx = peso;
        k.fill = GridBagConstraints.HORIZONTAL;
        k.anchor = GridBagConstraints.NORTHWEST;
        k.insets = new java.awt.Insets(0, 0, 0, 12);
        add(campo, k);
    }

    /** Un campo con su etiqueta encima. */
    static JPanel campo(String etiqueta, Component control) {
        JPanel p = new JPanel(new java.awt.BorderLayout(0, 3));
        p.setOpaque(false);
        p.add(Tema.etiquetaCampo(etiqueta), java.awt.BorderLayout.NORTH);
        p.add(control, java.awt.BorderLayout.CENTER);
        return p;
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
