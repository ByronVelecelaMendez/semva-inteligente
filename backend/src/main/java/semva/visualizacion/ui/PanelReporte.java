package semva.visualizacion.ui;

import semva.visualizacion.Fechas;
import semva.visualizacion.FiltroConsulta;
import semva.visualizacion.ReporteR01;
import semva.visualizacion.ServicioVisualizacion;

import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Font;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Reporte R-01: por cada variable, lecturas, minimo, promedio, maximo y alertas del periodo. */
class PanelReporte extends Pantalla {

    private static final String[] COLUMNAS = {"Variable", "Unidad", "Lecturas", "Mínimo", "Promedio", "Máximo", "Alertas"};

    private final ServicioVisualizacion servicio;
    private final BarraFiltros filtros;
    private final DefaultTableModel modelo = new DefaultTableModel(COLUMNAS, 0) {
        @Override
        public boolean isCellEditable(int f, int c) {
            return false;
        }
    };
    private final JTable tabla = new JTable(modelo);
    private final JLabel encabezado = new JLabel(" ");
    private final JLabel totales = new JLabel(" ");
    private final JButton exportar = Tema.secundario("Exportar CSV");
    private ReporteR01 ultimo;

    PanelReporte(VentanaPrincipal ventana, ServicioVisualizacion servicio) {
        super(ventana, "Reporte", "Reporte R-01 · Resumen por variable en un período");
        this.servicio = servicio;
        filtros = new BarraFiltros(servicio, BarraFiltros.ModoVariable.NINGUNA);
        JButton generar = Tema.primario("Generar reporte");
        generar.addActionListener(e -> generar());
        exportar.addActionListener(e -> exportar());
        exportar.setEnabled(false);
        acciones.add(exportar);
        acciones.add(generar);

        Tema.estiloTabla(tabla);
        DefaultTableCellRenderer derecha = Tema.celdaDerecha(false);
        for (int c = 2; c < COLUMNAS.length; c++) {
            tabla.getColumnModel().getColumn(c).setCellRenderer(derecha);
        }
        encabezado.setFont(Tema.fuente(Font.BOLD, 14f));
        encabezado.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 2, 0, 0));
        totales.setForeground(Tema.TEXTO_SUAVE);
        totales.setFont(Tema.fuente(Font.PLAIN, 12f));

        JPanel arriba = new JPanel(new BorderLayout());
        arriba.setOpaque(false);
        arriba.add(filtros, BorderLayout.NORTH);
        arriba.add(encabezado, BorderLayout.SOUTH);
        JPanel centro = new JPanel(new BorderLayout(0, 10));
        centro.setOpaque(false);
        centro.add(arriba, BorderLayout.NORTH);
        JScrollPane desplazamiento = new JScrollPane(tabla);
        desplazamiento.setBorder(Tema.bordeTarjeta(0));
        desplazamiento.getViewport().setBackground(Tema.BLANCO);
        centro.add(desplazamiento, BorderLayout.CENTER);
        centro.add(totales, BorderLayout.SOUTH);
        add(centro, BorderLayout.CENTER);
    }

    @Override
    void alMostrar() {
        filtros.recargar();
        modelo.setRowCount(0);
        encabezado.setText(" ");
        totales.setText("Elija el período y pulse Generar reporte.");
        exportar.setEnabled(false);
        ultimo = null;
    }

    private void generar() {
        FiltroConsulta f;
        try {
            f = filtros.filtro();
        } catch (IllegalArgumentException e) {
            Tareas.error(this, e);
            return;
        }
        Tareas.ejecutar(this, () -> {
            long inicio = System.nanoTime();
            ReporteR01 r = servicio.reporte(f.desde(), f.hasta(), f.idNodo());
            return new Object[] {r, (System.nanoTime() - inicio) / 1_000_000.0};
        }, r -> mostrar((ReporteR01) r[0], (double) r[1]));
    }

    private void mostrar(ReporteR01 r, double ms) {
        ultimo = r;
        modelo.setRowCount(0);
        for (ReporteR01.Fila f : r.filas()) {
            modelo.addRow(new Object[] {f.variable(), f.unidad(), f.lecturas(), num(f.minimo()), num(f.promedio()),
                    num(f.maximo()), f.alertas()});
        }
        encabezado.setText("Reporte R-01 · " + r.nodo() + " · " + Fechas.texto(r.desde()) + " a " + Fechas.texto(r.hasta()));
        String texto = r.totalLecturas() == 0
                ? "No hay lecturas en este período."
                : "Total: " + r.totalLecturas() + " lecturas · " + r.totalAlertas() + " alertas · generado en "
                        + Math.round(ms) + " ms";
        totales.setText(texto);
        exportar.setEnabled(true);
    }

    private static String num(BigDecimal v) {
        return v == null ? "—" : v.toPlainString().replace('.', ',');
    }

    private void exportar() {
        if (ultimo == null) {
            return;
        }
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new java.io.File("reporte-R01.csv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path destino = fc.getSelectedFile().toPath();
        ReporteR01 r = ultimo;
        Tareas.ejecutar(this, () -> {
            try {
                Files.writeString(destino, r.aCsv(), StandardCharsets.UTF_8);
                return destino;
            } catch (java.io.IOException e) {
                throw new IllegalStateException("No se pudo guardar el archivo: " + e.getMessage(), e);
            }
        }, p -> Tareas.aviso(this, "Reporte guardado en:\n" + p));
    }
}
