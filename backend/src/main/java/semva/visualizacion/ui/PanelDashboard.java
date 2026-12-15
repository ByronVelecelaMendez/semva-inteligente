package semva.visualizacion.ui;

import semva.modelo.Nodo;
import semva.modelo.Variable;
import semva.visualizacion.Calculos;
import semva.visualizacion.DatosDashboard;
import semva.visualizacion.Fechas;
import semva.visualizacion.FiltroConsulta;
import semva.visualizacion.ServicioVisualizacion;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Dashboard: los cinco graficos RD-01 a RD-05 mas un resumen, para el periodo y filtros elegidos. */
class PanelDashboard extends Pantalla {

    private final ServicioVisualizacion servicio;
    private final BarraFiltros filtros;
    private final JComboBox<Item<Integer>> ejeX = new JComboBox<>();
    private final JComboBox<Item<Integer>> ejeY = new JComboBox<>();
    private final GraficoBarras barras = new GraficoBarras();
    private final GraficoLineas lineas = new GraficoLineas();
    private final GraficoCircular circular = new GraficoCircular();
    private final GraficoHistograma histograma = new GraficoHistograma();
    private final GraficoDispersion dispersion = new GraficoDispersion();
    private final JLabel resumen = new JLabel(" ");
    private final JLabel tituloBarras = titulo("RD-01 · Promedio por nodo");
    private final JLabel tituloLineas = titulo("RD-02 · Evolución por hora");
    private final JLabel tituloHisto = titulo("RD-04 · Histograma");

    PanelDashboard(VentanaPrincipal ventana, ServicioVisualizacion servicio) {
        super(ventana, "DASHBOARD", "Gráficos RD-01 a RD-05 del período elegido");
        this.servicio = servicio;
        filtros = new BarraFiltros(servicio, BarraFiltros.ModoVariable.OBLIGATORIA);
        JButton actualizar = new JButton("Actualizar gráficos");
        actualizar.addActionListener(e -> actualizar());
        JPanel fila2 = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 4));
        fila2.add(new JLabel("Dispersión RD-05 · eje X:"));
        fila2.add(ejeX);
        fila2.add(new JLabel("eje Y:"));
        fila2.add(ejeY);
        fila2.add(actualizar);
        JPanel controles = new JPanel(new GridLayout(2, 1));
        controles.add(filtros);
        controles.add(fila2);

        JPanel rejilla = new JPanel(new GridLayout(2, 3, 10, 10));
        rejilla.add(tarjeta(tituloBarras, barras));
        rejilla.add(tarjeta(tituloLineas, lineas));
        rejilla.add(tarjeta(titulo("RD-03 · Alertas por variable"), circular));
        rejilla.add(tarjeta(tituloHisto, histograma));
        rejilla.add(tarjeta(titulo("RD-05 · Dispersión"), dispersion));
        resumen.setVerticalAlignment(javax.swing.SwingConstants.TOP);
        rejilla.add(tarjeta(titulo("Resumen"), resumen));

        JPanel centro = new JPanel(new BorderLayout(0, 6));
        centro.add(controles, BorderLayout.NORTH);
        centro.add(rejilla, BorderLayout.CENTER);
        add(centro, BorderLayout.CENTER);
        oscurecer(this);
    }

    /** Fondo negro y textos claros en toda la pantalla (los botones y combos conservan su aspecto). */
    private static void oscurecer(java.awt.Container c) {
        if (c instanceof JPanel p) {
            p.setOpaque(true);
            p.setBackground(Paleta.SUPERFICIE);
        }
        for (Component h : c.getComponents()) {
            if (h instanceof JLabel l) {
                l.setForeground(Paleta.TEXTO);
            } else if (h instanceof java.awt.Container cc && !(h instanceof javax.swing.JComboBox)
                    && !(h instanceof javax.swing.AbstractButton)) {
                oscurecer(cc);
            }
        }
    }

    private static JLabel titulo(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 13f));
        l.setBorder(BorderFactory.createEmptyBorder(8, 10, 0, 10));
        return l;
    }

    private static JPanel tarjeta(JLabel titulo, Component contenido) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Paleta.SUPERFICIE);
        p.setBorder(BorderFactory.createLineBorder(new Color(0x3A3A3A)));
        p.add(titulo, BorderLayout.NORTH);
        p.add(contenido, BorderLayout.CENTER);
        return p;
    }

    @Override
    void alMostrar() {
        filtros.recargar();
        Item<Integer> x = (Item<Integer>) ejeX.getSelectedItem();
        Item<Integer> y = (Item<Integer>) ejeY.getSelectedItem();
        ejeX.removeAllItems();
        ejeY.removeAllItems();
        for (Variable v : servicio.variables()) {
            ejeX.addItem(new Item<>(v.id(), v.nombre()));
            ejeY.addItem(new Item<>(v.id(), v.nombre()));
        }
        if (ejeX.getItemCount() > 1) {
            ejeX.setSelectedIndex(x == null ? 0 : indice(ejeX, x.valor(), 0));
            ejeY.setSelectedIndex(y == null ? 1 : indice(ejeY, y.valor(), 1));
        }
        actualizar();
    }

    private static int indice(JComboBox<Item<Integer>> combo, Integer id, int porDefecto) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (combo.getItemAt(i).valor().equals(id)) {
                return i;
            }
        }
        return porDefecto;
    }

    private void actualizar() {
        FiltroConsulta f;
        try {
            f = filtros.filtro();
        } catch (IllegalArgumentException e) {
            Tareas.error(this, e);
            return;
        }
        Integer idVar = filtros.idVariable();
        Item<Integer> x = (Item<Integer>) ejeX.getSelectedItem();
        Item<Integer> y = (Item<Integer>) ejeY.getSelectedItem();
        if (idVar == null || x == null || y == null) {
            return;
        }
        Tareas.ejecutar(this, () -> {
            DatosDashboard d = servicio.dashboard(f.desde(), f.hasta(), f.idNodo(), idVar, x.valor(), y.valor());
            return new Object[] {d, servicio.variables(), servicio.nodos()};
        }, r -> mostrar(f, idVar, x.valor(), y.valor(), (DatosDashboard) r[0], (List<Variable>) r[1], (List<Nodo>) r[2]));
    }

    private void mostrar(FiltroConsulta f, int idVar, int idX, int idY, DatosDashboard d,
                         List<Variable> variables, List<Nodo> nodos) {
        Map<Integer, Variable> porId = new HashMap<>();
        variables.forEach(v -> porId.put(v.id(), v));
        Map<Integer, String> nombresNodo = new HashMap<>();
        nodos.forEach(n -> nombresNodo.put(n.id(), n.nombre()));
        Variable var = porId.get(idVar);
        String unidad = var == null ? "" : var.unidad();
        String nombreVar = var == null ? "" : var.nombre();

        // RD-01
        tituloBarras.setText("RD-01 · Promedio de " + nombreVar + " por nodo");
        List<String> et = new ArrayList<>();
        List<Double> vals = new ArrayList<>();
        List<Color> cols = new ArrayList<>();
        List<String> det = new ArrayList<>();
        for (Calculos.PromedioNodo p : d.promedioPorNodo()) {
            String nombre = nombresNodo.getOrDefault(p.idNodo(), "Nodo " + p.idNodo());
            et.add(nombre);
            vals.add(p.promedio().doubleValue());
            cols.add(Paleta.serie(p.idNodo()));
            det.add(nombre + " · promedio " + GraficoBase.num(p.promedio().doubleValue()) + " " + unidad
                    + " (" + p.lecturas() + " lecturas)");
        }
        barras.setDatos(et, vals, cols, det);

        // RD-02
        tituloLineas.setText("RD-02 · " + nombreVar + " por hora");
        List<GraficoLineas.Serie> series = new ArrayList<>();
        d.seriePorHora().forEach((idNodo, puntos) -> {
            List<java.time.LocalDateTime> xs = new ArrayList<>();
            List<Double> ys = new ArrayList<>();
            for (Calculos.PuntoHora p : puntos) {
                xs.add(p.hora());
                ys.add(p.promedio().doubleValue());
            }
            series.add(new GraficoLineas.Serie(nombresNodo.getOrDefault(idNodo, "Nodo " + idNodo),
                    Paleta.serie(idNodo), xs, ys));
        });
        lineas.setDatos(series, unidad);

        // RD-03
        List<String> nombresAlerta = new ArrayList<>();
        List<Long> cantidades = new ArrayList<>();
        List<Color> coloresAlerta = new ArrayList<>();
        d.alertasPorVariable().forEach((nombre, cantidad) -> {
            nombresAlerta.add(nombre);
            cantidades.add(cantidad);
            int id = variables.stream().filter(v -> v.nombre().equals(nombre)).mapToInt(Variable::id).findFirst().orElse(1);
            coloresAlerta.add(Paleta.serie(id));
        });
        circular.setDatos(nombresAlerta, cantidades, coloresAlerta);

        // RD-04
        tituloHisto.setText("RD-04 · Histograma de " + nombreVar);
        histograma.setDatos(d.histograma(), unidad);

        // RD-05
        Variable vx = porId.get(idX);
        Variable vy = porId.get(idY);
        List<GraficoDispersion.Punto> puntos = new ArrayList<>();
        for (Calculos.PuntoDispersion p : d.dispersion()) {
            puntos.add(new GraficoDispersion.Punto(p.idNodo(), nombresNodo.getOrDefault(p.idNodo(), "Nodo " + p.idNodo()),
                    p.x().doubleValue(), p.y().doubleValue(), Fechas.texto(p.fechaHora())));
        }
        dispersion.setDatos(puntos, vx == null ? "X" : vx.nombre(), vx == null ? "" : vx.unidad(),
                vy == null ? "Y" : vy.nombre(), vy == null ? "" : vy.unidad());

        String texto = d.totalLecturas() == 0
                ? "No hay lecturas en este período."
                : d.totalLecturas() + " lecturas · " + d.totalAlertas() + " alertas · cargado en "
                        + Math.round(d.milisegundos()) + " ms";
        resumen.setText("<html><div style='padding:10px;width:300px'><b style='font-size:15px'>"
                + d.totalLecturas() + "</b> lecturas<br><b style='font-size:15px'>" + d.totalAlertas()
                + "</b> alertas<br><br>Período:<br>" + Fechas.texto(f.desde()) + " a " + Fechas.texto(f.hasta())
                + "<br><br>Tiempo de carga: <b>" + Math.round(d.milisegundos()) + " ms</b></div></html>");
    }
}
