package semva.visualizacion.ui;

import semva.modelo.Lectura;
import semva.modelo.Nodo;
import semva.modelo.Variable;
import semva.visualizacion.Fechas;
import semva.visualizacion.FiltroConsulta;
import semva.visualizacion.ServicioVisualizacion;

import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Pantalla C-01: consulta de lecturas por periodo, variable y nodo, con exportacion a CSV. */
class PanelConsulta extends Pantalla {

    private static final String[] COLUMNAS = {"Id", "Nodo", "Variable", "Valor", "Unidad", "Fecha y hora"};

    private final ServicioVisualizacion servicio;
    private final BarraFiltros filtros;
    private final DefaultTableModel modelo = new DefaultTableModel(COLUMNAS, 0) {
        @Override
        public boolean isCellEditable(int fila, int columna) {
            return false;
        }

        @Override
        public Class<?> getColumnClass(int c) {
            return switch (c) {
                case 0 -> Long.class;
                case 3 -> BigDecimal.class;
                default -> String.class;
            };
        }
    };
    private final JTable tabla = new JTable(modelo);
    private final JLabel resumen = new JLabel(" ");
    private final JButton exportar = Tema.secundario("Exportar CSV");
    private FiltroConsulta ultimoFiltro;

    PanelConsulta(VentanaPrincipal ventana, ServicioVisualizacion servicio) {
        super(ventana, "Consultar lecturas", "Pantalla C-01 · Lecturas guardadas por período, variable y nodo");
        this.servicio = servicio;
        filtros = new BarraFiltros(servicio, BarraFiltros.ModoVariable.OPCIONAL);
        JButton consultar = Tema.primario("Consultar");
        consultar.addActionListener(e -> consultar());
        exportar.addActionListener(e -> exportar());
        exportar.setEnabled(false);
        acciones.add(exportar);
        acciones.add(consultar);

        tabla.setRowSorter(new TableRowSorter<>(modelo));
        Tema.estiloTabla(tabla);
        tabla.setFillsViewportHeight(true);
        tabla.setAutoCreateRowSorter(true);
        DefaultTableCellRenderer derecha = Tema.celdaDerecha(true);
        tabla.getColumnModel().getColumn(3).setCellRenderer(derecha);
        tabla.getColumnModel().getColumn(0).setMaxWidth(90);
        tabla.getColumnModel().getColumn(4).setMaxWidth(110);
        tabla.getColumnModel().getColumn(5).setPreferredWidth(160);
        resumen.setForeground(Tema.TEXTO_SUAVE);
        resumen.setFont(Tema.fuente(java.awt.Font.PLAIN, 12f));

        JPanel centro = new JPanel(new BorderLayout(0, 10));
        centro.setOpaque(false);
        centro.add(filtros, BorderLayout.NORTH);
        JScrollPane desplazamiento = new JScrollPane(tabla);
        desplazamiento.setBorder(Tema.bordeTarjeta(0));
        desplazamiento.getViewport().setBackground(Tema.BLANCO);
        centro.add(desplazamiento, BorderLayout.CENTER);
        centro.add(resumen, BorderLayout.SOUTH);
        add(centro, BorderLayout.CENTER);
    }

    @Override
    void alMostrar() {
        filtros.recargar();
        modelo.setRowCount(0);
        exportar.setEnabled(false);
        resumen.setText("Elija el período y pulse Consultar.");
        ultimoFiltro = null;
    }

    private void consultar() {
        FiltroConsulta f;
        try {
            f = filtros.filtro();
        } catch (IllegalArgumentException e) {
            Tareas.error(this, e);
            return;
        }
        Tareas.ejecutar(this, () -> {
            long inicio = System.nanoTime();
            List<Lectura> lecturas = servicio.consultar(f);
            Map<Integer, Variable> variables = new HashMap<>();
            servicio.variables().forEach(v -> variables.put(v.id(), v));
            Map<Integer, String> nodos = new HashMap<>();
            for (Nodo n : servicio.nodos()) {
                nodos.put(n.id(), n.nombre());
            }
            double ms = (System.nanoTime() - inicio) / 1_000_000.0;
            return new Object[] {lecturas, variables, nodos, ms};
        }, r -> mostrar(f, r));
    }

    @SuppressWarnings("unchecked")
    private void mostrar(FiltroConsulta f, Object[] r) {
        List<Lectura> lecturas = (List<Lectura>) r[0];
        Map<Integer, Variable> variables = (Map<Integer, Variable>) r[1];
        Map<Integer, String> nodos = (Map<Integer, String>) r[2];
        double ms = (double) r[3];
        modelo.setRowCount(0);
        for (Lectura l : lecturas) {
            Variable v = variables.get(l.idVariable());
            modelo.addRow(new Object[] {l.id(), nodos.getOrDefault(l.idNodo(), "Nodo " + l.idNodo()),
                    v == null ? "Variable " + l.idVariable() : v.nombre(), l.valor(),
                    v == null ? "" : v.unidad(), Fechas.textoConSegundos(l.fechaHora())});
        }
        ultimoFiltro = f;
        exportar.setEnabled(!lecturas.isEmpty());
        String texto = lecturas.isEmpty()
                ? "No hay lecturas en el período " + Fechas.texto(f.desde()) + " a " + Fechas.texto(f.hasta()) + "."
                : lecturas.size() + " lecturas · " + Fechas.texto(f.desde()) + " a " + Fechas.texto(f.hasta())
                        + " · cargado en " + Math.round(ms) + " ms";
        resumen.setText(texto);
    }

    private void exportar() {
        if (ultimoFiltro == null) {
            return;
        }
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new java.io.File("lecturas.csv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path destino = fc.getSelectedFile().toPath();
        FiltroConsulta f = ultimoFiltro;
        Tareas.ejecutar(this, () -> servicio.exportarCsv(f, destino),
                n -> Tareas.aviso(this, "Se guardaron " + n + " lecturas en:\n" + destino));
    }
}
