package semva.almacenamiento;

import semva.modelo.Alerta;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Guarda las alertas (ALG-02, paso 7) y las cuenta por variable (reporte R-01 y grafico RD-03). */
public class AlertaRepositorio {

    private final Conexion conexion;

    public AlertaRepositorio(Conexion conexion) {
        this.conexion = conexion;
    }

    public Alerta guardar(Alerta alerta) {
        String sql = "INSERT INTO alerta (id_lectura, tipo, mensaje, fecha_hora) VALUES (?, ?, ?, ?) RETURNING id_alerta";
        try (Connection c = conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, alerta.idLectura());
            ps.setString(2, alerta.tipo());
            ps.setString(3, alerta.mensaje());
            ps.setObject(4, alerta.fechaHora());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new Alerta(rs.getLong(1), alerta.idLectura(), alerta.tipo(), alerta.mensaje(), alerta.fechaHora());
            }
        } catch (SQLException e) {
            throw new AlmacenamientoException("No se pudo guardar la alerta: " + e.getMessage(), e);
        }
    }

    /** Alertas generadas en el periodo, de la mas antigua a la mas reciente. */
    public List<Alerta> listar(LocalDateTime inicio, LocalDateTime fin) {
        String sql = "SELECT id_alerta, id_lectura, tipo, mensaje, fecha_hora FROM alerta "
                + "WHERE fecha_hora BETWEEN ? AND ? ORDER BY fecha_hora";
        try (Connection c = conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, inicio);
            ps.setObject(2, fin);
            try (ResultSet rs = ps.executeQuery()) {
                List<Alerta> lista = new ArrayList<>();
                while (rs.next()) {
                    lista.add(new Alerta(rs.getLong("id_alerta"), rs.getLong("id_lectura"), rs.getString("tipo"),
                            rs.getString("mensaje"), rs.getObject("fecha_hora", LocalDateTime.class)));
                }
                return lista;
            }
        } catch (SQLException e) {
            throw new AlmacenamientoException("No se pudieron consultar las alertas: " + e.getMessage(), e);
        }
    }

    /** Cantidad de alertas por nombre de variable en el periodo (de la lectura que las origino). */
    public Map<String, Long> contarPorVariable(LocalDateTime inicio, LocalDateTime fin) {
        String sql = "SELECT v.nombre, COUNT(*) FROM alerta a "
                + "JOIN lectura l ON l.id_lectura = a.id_lectura "
                + "JOIN variable v ON v.id_variable = l.id_variable "
                + "WHERE l.fecha_hora BETWEEN ? AND ? GROUP BY v.nombre ORDER BY v.nombre";
        try (Connection c = conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, inicio);
            ps.setObject(2, fin);
            try (ResultSet rs = ps.executeQuery()) {
                Map<String, Long> conteo = new LinkedHashMap<>();
                while (rs.next()) {
                    conteo.put(rs.getString(1), rs.getLong(2));
                }
                return conteo;
            }
        } catch (SQLException e) {
            throw new AlmacenamientoException("No se pudieron contar las alertas: " + e.getMessage(), e);
        }
    }
}
