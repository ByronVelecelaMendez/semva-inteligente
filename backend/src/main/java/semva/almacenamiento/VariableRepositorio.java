package semva.almacenamiento;

import semva.modelo.Variable;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Consulta de variables y de su rango valido (usado por la validacion de ALG-01). */
public class VariableRepositorio {

    private final Conexion conexion;

    public VariableRepositorio(Conexion conexion) {
        this.conexion = conexion;
    }

    public List<Variable> listar() {
        String sql = "SELECT id_variable, nombre, unidad, rango_min, rango_max FROM variable ORDER BY id_variable";
        try (Connection c = conexion.abrir();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Variable> lista = new ArrayList<>();
            while (rs.next()) {
                lista.add(leer(rs));
            }
            return lista;
        } catch (SQLException e) {
            throw new AlmacenamientoException("No se pudieron consultar las variables: " + e.getMessage(), e);
        }
    }

    public Optional<Variable> obtener(int idVariable) {
        String sql = "SELECT id_variable, nombre, unidad, rango_min, rango_max FROM variable WHERE id_variable = ?";
        try (Connection c = conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idVariable);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(leer(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new AlmacenamientoException("No se pudo consultar la variable " + idVariable + ": " + e.getMessage(), e);
        }
    }

    private Variable leer(ResultSet rs) throws SQLException {
        return new Variable(rs.getInt("id_variable"), rs.getString("nombre"), rs.getString("unidad"),
                rs.getBigDecimal("rango_min"), rs.getBigDecimal("rango_max"));
    }
}
