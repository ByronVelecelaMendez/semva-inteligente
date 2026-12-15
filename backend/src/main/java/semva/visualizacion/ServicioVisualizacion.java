package semva.visualizacion;

import semva.almacenamiento.AlertaRepositorio;
import semva.almacenamiento.AlmacenamientoException;
import semva.almacenamiento.Conexion;
import semva.almacenamiento.ExportadorCsv;
import semva.almacenamiento.LecturaRepositorio;
import semva.almacenamiento.UmbralRepositorio;
import semva.almacenamiento.VariableRepositorio;
import semva.modelo.Alerta;
import semva.modelo.Lectura;
import semva.modelo.Nodo;
import semva.modelo.Umbral;
import semva.modelo.Variable;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Modulo de visualizacion: consulta los datos guardados y arma lo que muestran las pantallas
 * (consulta C-01, reporte R-01 y dashboard RD-01 a RD-05). Usa los repositorios del modulo de
 * almacenamiento: LecturaRepositorio.consultar, AlertaRepositorio.contarPorVariable/listar,
 * UmbralRepositorio, VariableRepositorio y ExportadorCsv. Solo lee, salvo guardarUmbral.
 */
public class ServicioVisualizacion {

    /** Intervalos del histograma RD-04. */
    public static final int INTERVALOS_HISTOGRAMA = 10;

    private final Conexion conexion;
    private final LecturaRepositorio lecturas;
    private final AlertaRepositorio alertas;
    private final VariableRepositorio variables;
    private final UmbralRepositorio umbrales;
    private final ExportadorCsv exportador;

    public ServicioVisualizacion(Conexion conexion) {
        this.conexion = conexion;
        this.lecturas = new LecturaRepositorio(conexion);
        this.alertas = new AlertaRepositorio(conexion);
        this.variables = new VariableRepositorio(conexion);
        this.umbrales = new UmbralRepositorio(conexion);
        this.exportador = new ExportadorCsv(conexion);
    }

    // ---- catalogos ----

    public List<Variable> variables() {
        return variables.listar();
    }

    public List<Nodo> nodos() {
        return listarNodos(conexion);
    }

    public Optional<Umbral> umbral(int idVariable) {
        return umbrales.obtener(idVariable);
    }

    /** Crea o actualiza el umbral de la variable (minimo debe ser menor que maximo). */
    public Umbral guardarUmbral(int idVariable, BigDecimal minimo, BigDecimal maximo) {
        return umbrales.guardar(idVariable, minimo, maximo);
    }

    /** {primera lectura, ultima lectura}; las dos son null si todavia no hay lecturas. */
    public LocalDateTime[] periodoGuardado() {
        String sql = "SELECT MIN(fecha_hora), MAX(fecha_hora) FROM lectura";
        try (Connection c = conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            Timestamp primera = rs.getTimestamp(1);
            Timestamp ultima = rs.getTimestamp(2);
            return new LocalDateTime[] {primera == null ? null : primera.toLocalDateTime(),
                    ultima == null ? null : ultima.toLocalDateTime()};
        } catch (SQLException e) {
            throw new AlmacenamientoException("No se pudo consultar el periodo de las lecturas: " + e.getMessage(), e);
        }
    }

    /** Periodo de los datos guardados; si no hay datos, las ultimas 24 horas. */
    public LocalDateTime[] periodoPorDefecto() {
        LocalDateTime[] guardado = periodoGuardado();
        if (guardado[0] == null || guardado[1] == null) {
            LocalDateTime ahora = LocalDateTime.now().withNano(0);
            return new LocalDateTime[] {ahora.minusHours(24), ahora};
        }
        return guardado;
    }

    // ---- consulta C-01 ----

    /** Consulta C-01: lecturas del periodo, con filtros opcionales de variable y nodo. */
    public List<Lectura> consultar(FiltroConsulta f) {
        return lecturas.consultar(f.desde(), f.hasta(), f.idVariable(), f.idNodo());
    }

    /** Escribe las lecturas del filtro en un archivo CSV. Devuelve cuantas exporto. */
    public int exportarCsv(FiltroConsulta f, Path destino) {
        return exportador.exportar(f.desde(), f.hasta(), f.idVariable(), f.idNodo(), destino);
    }

    // ---- alertas ----

    /**
     * Cantidad de alertas por nombre de variable en el periodo. Sin nodo usa
     * AlertaRepositorio.contarPorVariable; con nodo cuenta solo las alertas de las lecturas de ese nodo.
     */
    public Map<String, Long> alertasPorVariable(LocalDateTime desde, LocalDateTime hasta, Integer idNodo) {
        if (idNodo == null) {
            return alertas.contarPorVariable(desde, hasta);
        }
        return contarAlertasDelNodo(desde, hasta, lecturas.consultar(desde, hasta, null, idNodo));
    }

    private Map<String, Long> contarAlertasDelNodo(LocalDateTime desde, LocalDateTime hasta, List<Lectura> delNodo) {
        Map<Long, Lectura> porId = new HashMap<>();
        for (Lectura l : delNodo) {
            porId.put(l.id(), l);
        }
        Map<Integer, String> nombres = new HashMap<>();
        for (Variable v : variables.listar()) {
            nombres.put(v.id(), v.nombre());
        }
        Map<String, Long> conteo = new LinkedHashMap<>();
        for (Alerta a : alertas.listar(desde, hasta)) {
            Lectura l = porId.get(a.idLectura());
            if (l != null) {
                conteo.merge(nombres.getOrDefault(l.idVariable(), "Variable " + l.idVariable()), 1L, Long::sum);
            }
        }
        return conteo;
    }

    // ---- reporte R-01 ----

    public ReporteR01 reporte(LocalDateTime desde, LocalDateTime hasta, Integer idNodo) {
        List<Lectura> delPeriodo = lecturas.consultar(desde, hasta, null, idNodo);
        Map<String, Long> alertasPorVariable = idNodo == null
                ? alertas.contarPorVariable(desde, hasta)
                : contarAlertasDelNodo(desde, hasta, delPeriodo);
        return ReporteR01.generar(desde, hasta, nombreNodo(idNodo), delPeriodo, variables.listar(), alertasPorVariable);
    }

    // ---- dashboard RD-01 a RD-05 ----

    /**
     * Consulta una sola vez las lecturas del periodo y calcula los cinco graficos.
     *
     * @param idVariable variable de RD-01, RD-02 y RD-04
     * @param idX        variable del eje X de RD-05
     * @param idY        variable del eje Y de RD-05
     */
    public DatosDashboard dashboard(LocalDateTime desde, LocalDateTime hasta, Integer idNodo,
                                    int idVariable, int idX, int idY) {
        long inicio = System.nanoTime();
        List<Lectura> delPeriodo = lecturas.consultar(desde, hasta, null, idNodo);
        Map<String, Long> alertasPorVariable = idNodo == null
                ? alertas.contarPorVariable(desde, hasta)
                : contarAlertasDelNodo(desde, hasta, delPeriodo);
        long totalAlertas = 0;
        for (long n : alertasPorVariable.values()) {
            totalAlertas += n;
        }
        DatosDashboard datos = new DatosDashboard(delPeriodo.size(), totalAlertas,
                Calculos.promedioPorNodo(delPeriodo, idVariable),
                Calculos.seriePorHora(delPeriodo, idVariable),
                alertasPorVariable,
                Calculos.histograma(delPeriodo, idVariable, INTERVALOS_HISTOGRAMA),
                Calculos.dispersion(delPeriodo, idX, idY),
                0);
        double ms = (System.nanoTime() - inicio) / 1_000_000.0;
        return new DatosDashboard(datos.totalLecturas(), datos.totalAlertas(), datos.promedioPorNodo(),
                datos.seriePorHora(), datos.alertasPorVariable(), datos.histograma(), datos.dispersion(), ms);
    }

    // ---- utilidades ----

    private String nombreNodo(Integer idNodo) {
        if (idNodo == null) {
            return "Todos los nodos";
        }
        for (Nodo n : nodos()) {
            if (n.id() == idNodo) {
                return n.nombre();
            }
        }
        return "Nodo " + idNodo;
    }

    static List<Nodo> listarNodos(Conexion conexion) {
        String sql = "SELECT id_nodo, nombre, ubicacion, estado FROM nodo ORDER BY id_nodo";
        try (Connection c = conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Nodo> lista = new ArrayList<>();
            while (rs.next()) {
                lista.add(new Nodo(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4)));
            }
            return lista;
        } catch (SQLException e) {
            throw new AlmacenamientoException("No se pudieron consultar los nodos: " + e.getMessage(), e);
        }
    }
}
