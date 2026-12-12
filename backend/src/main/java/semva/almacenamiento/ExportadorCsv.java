package semva.almacenamiento;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;

/**
 * Exporta el historico de lecturas a un archivo CSV (UTF-8 con marca BOM, separado por comas)
 * para abrirlo en una hoja de calculo. La marca BOM hace que Excel muestre bien tildes y simbolos como grados. Columnas: id_lectura, nodo, variable, unidad, valor, fecha_hora.
 */
public class ExportadorCsv {

    /** Marca de orden de bytes UTF-8: Excel la usa para reconocer la codificacion. */
    static final char BOM = '\uFEFF';

    private final Conexion conexion;

    public ExportadorCsv(Conexion conexion) {
        this.conexion = conexion;
    }

    /**
     * Escribe las lecturas entre dos fechas (ambas incluidas) en el archivo destino.
     * idVariable e idNodo son filtros opcionales (null = todos). Devuelve cuantas lecturas exporto.
     */
    public int exportar(LocalDateTime inicio, LocalDateTime fin, Integer idVariable, Integer idNodo, Path destino) {
        if (inicio == null || fin == null || inicio.isAfter(fin)) {
            throw new IllegalArgumentException("Periodo no valido");
        }
        if (destino == null) {
            throw new IllegalArgumentException("Falta el archivo de destino");
        }
        String sql = "SELECT l.id_lectura, n.nombre AS nodo, v.nombre AS variable, v.unidad, l.valor, l.fecha_hora "
                + "FROM lectura l JOIN nodo n ON n.id_nodo = l.id_nodo "
                + "JOIN variable v ON v.id_variable = l.id_variable "
                + "WHERE l.fecha_hora BETWEEN ? AND ? "
                + "AND (?::int IS NULL OR l.id_variable = ?::int) "
                + "AND (?::int IS NULL OR l.id_nodo = ?::int) "
                + "ORDER BY l.fecha_hora, l.id_nodo, l.id_variable";
        try (Connection c = conexion.abrir();
             PreparedStatement ps = c.prepareStatement(sql);
             BufferedWriter out = Files.newBufferedWriter(destino, StandardCharsets.UTF_8)) {
            ps.setObject(1, inicio);
            ps.setObject(2, fin);
            ps.setObject(3, idVariable, java.sql.Types.INTEGER);
            ps.setObject(4, idVariable, java.sql.Types.INTEGER);
            ps.setObject(5, idNodo, java.sql.Types.INTEGER);
            ps.setObject(6, idNodo, java.sql.Types.INTEGER);
            out.write(BOM);
            out.write("id_lectura,nodo,variable,unidad,valor,fecha_hora\n");
            int total = 0;
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.write(rs.getLong("id_lectura") + "," + campo(rs.getString("nodo")) + ","
                            + campo(rs.getString("variable")) + "," + campo(rs.getString("unidad")) + ","
                            + rs.getBigDecimal("valor").toPlainString() + ","
                            + rs.getObject("fecha_hora", LocalDateTime.class) + "\n");
                    total++;
                }
            }
            return total;
        } catch (SQLException e) {
            throw new AlmacenamientoException("No se pudo exportar el historico: " + e.getMessage(), e);
        } catch (IOException e) {
            throw new AlmacenamientoException("No se pudo escribir el archivo " + destino + ": " + e.getMessage(), e);
        }
    }

    /** Escapa un texto para CSV: si trae coma, comillas o salto de linea, lo encierra en comillas. */
    static String campo(String texto) {
        if (texto == null) {
            return "";
        }
        if (texto.contains(",") || texto.contains("\"") || texto.contains("\n") || texto.contains("\r")) {
            return "\"" + texto.replace("\"", "\"\"") + "\"";
        }
        return texto;
    }
}
