package semva.almacenamiento;

import semva.modelo.Lectura;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Guarda lecturas (ALG-01, paso 6) y las consulta por periodo y filtros (ALG-04). */
public class LecturaRepositorio {

    private final Conexion conexion;

    public LecturaRepositorio(Conexion conexion) {
        this.conexion = conexion;
    }

    /**
     * Guarda la lectura. Devuelve la lectura con su id, o vacio si ya existia
     * una con el mismo nodo, variable y fecha-hora (lectura duplicada).
     */
    public Optional<Lectura> guardar(Lectura lectura) {
        String sql = "INSERT INTO lectura (id_nodo, id_variable, valor, fecha_hora) VALUES (?, ?, ?, ?) "
                + "ON CONFLICT (id_nodo, id_variable, fecha_hora) DO NOTHING RETURNING id_lectura";
        try (Connection c = conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, lectura.idNodo());
            ps.setInt(2, lectura.idVariable());
            ps.setBigDecimal(3, lectura.valor());
            ps.setObject(4, lectura.fechaHora());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(new Lectura(rs.getLong(1), lectura.idNodo(), lectura.idVariable(),
                        lectura.valor(), lectura.fechaHora()));
            }
        } catch (SQLException e) {
            throw new AlmacenamientoException("No se pudo guardar la lectura: " + e.getMessage(), e);
        }
    }

    /**
     * Consulta C-01 (ALG-04): lecturas entre dos fechas, ambas incluidas.
     * idVariable e idNodo son filtros opcionales: con null no filtran.
     */
    public List<Lectura> consultar(LocalDateTime inicio, LocalDateTime fin, Integer idVariable, Integer idNodo) {
        if (inicio == null || fin == null || inicio.isAfter(fin)) {
            throw new IllegalArgumentException("Periodo no valido");
        }
        String sql = "SELECT id_lectura, id_nodo, id_variable, valor, fecha_hora FROM lectura "
                + "WHERE fecha_hora BETWEEN ? AND ? "
                + "AND (?::int IS NULL OR id_variable = ?::int) "
                + "AND (?::int IS NULL OR id_nodo = ?::int) "
                + "ORDER BY fecha_hora, id_nodo, id_variable";
        try (Connection c = conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, inicio);
            ps.setObject(2, fin);
            ps.setObject(3, idVariable, java.sql.Types.INTEGER);
            ps.setObject(4, idVariable, java.sql.Types.INTEGER);
            ps.setObject(5, idNodo, java.sql.Types.INTEGER);
            ps.setObject(6, idNodo, java.sql.Types.INTEGER);
            try (ResultSet rs = ps.executeQuery()) {
                List<Lectura> lista = new ArrayList<>();
                while (rs.next()) {
                    lista.add(new Lectura(rs.getLong("id_lectura"), rs.getInt("id_nodo"),
                            rs.getInt("id_variable"), rs.getBigDecimal("valor"),
                            rs.getObject("fecha_hora", LocalDateTime.class)));
                }
                return lista;
            }
        } catch (SQLException e) {
            throw new AlmacenamientoException("No se pudieron consultar las lecturas: " + e.getMessage(), e);
        }
    }
}
