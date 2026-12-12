package semva.almacenamiento;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;

/**
 * Limpieza del historico: elimina las lecturas anteriores a una fecha para que la base
 * no crezca sin control. Las alertas de esas lecturas se eliminan con ellas (ON DELETE CASCADE).
 */
public class LimpiezaHistorico {

    private final Conexion conexion;

    public LimpiezaHistorico(Conexion conexion) {
        this.conexion = conexion;
    }

    /** Cuenta las lecturas anteriores al limite, sin borrar nada (vista previa). */
    public long contarAnterioresA(LocalDateTime limite) {
        exigirLimite(limite);
        String sql = "SELECT COUNT(*) FROM lectura WHERE fecha_hora < ?";
        try (Connection c = conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, limite);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        } catch (SQLException e) {
            throw new AlmacenamientoException("No se pudo contar el historico: " + e.getMessage(), e);
        }
    }

    /** Elimina las lecturas anteriores al limite (la fecha limite no se elimina). Devuelve cuantas. */
    public int eliminarAnterioresA(LocalDateTime limite) {
        exigirLimite(limite);
        String sql = "DELETE FROM lectura WHERE fecha_hora < ?";
        try (Connection c = conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, limite);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new AlmacenamientoException("No se pudo limpiar el historico: " + e.getMessage(), e);
        }
    }

    private static void exigirLimite(LocalDateTime limite) {
        if (limite == null) {
            throw new IllegalArgumentException("Falta la fecha limite");
        }
    }
}
