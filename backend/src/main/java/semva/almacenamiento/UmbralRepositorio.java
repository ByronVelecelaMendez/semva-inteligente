package semva.almacenamiento;

import semva.modelo.Umbral;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/** Guarda y consulta el umbral de cada variable (ALG-03 y ALG-02). */
public class UmbralRepositorio {

    private final Conexion conexion;

    public UmbralRepositorio(Conexion conexion) {
        this.conexion = conexion;
    }

    /** Crea el umbral de la variable o lo actualiza si ya existe (ALG-03, paso 5). */
    public Umbral guardar(int idVariable, BigDecimal minimo, BigDecimal maximo) {
        if (minimo.compareTo(maximo) >= 0) {
            throw new IllegalArgumentException("Minimo debe ser menor que maximo");
        }
        String sql = "INSERT INTO umbral (id_variable, minimo, maximo) VALUES (?, ?, ?) "
                + "ON CONFLICT (id_variable) DO UPDATE SET minimo = EXCLUDED.minimo, maximo = EXCLUDED.maximo "
                + "RETURNING id_umbral";
        try (Connection c = conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idVariable);
            ps.setBigDecimal(2, minimo);
            ps.setBigDecimal(3, maximo);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new Umbral(rs.getInt(1), idVariable, minimo, maximo);
            }
        } catch (SQLException e) {
            throw new AlmacenamientoException("No se pudo guardar el umbral: " + e.getMessage(), e);
        }
    }

    public Optional<Umbral> obtener(int idVariable) {
        String sql = "SELECT id_umbral, id_variable, minimo, maximo FROM umbral WHERE id_variable = ?";
        try (Connection c = conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idVariable);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(new Umbral(rs.getInt("id_umbral"), rs.getInt("id_variable"),
                        rs.getBigDecimal("minimo"), rs.getBigDecimal("maximo")));
            }
        } catch (SQLException e) {
            throw new AlmacenamientoException("No se pudo consultar el umbral: " + e.getMessage(), e);
        }
    }
}
