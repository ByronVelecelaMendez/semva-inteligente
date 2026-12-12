package semva.almacenamiento;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Datos de conexion a PostgreSQL. Se leen, en este orden, de:
 * variables de entorno (SEMVA_DB_URL, SEMVA_DB_USER, SEMVA_DB_PASSWORD),
 * del archivo db.properties (que no se sube a Git) o de valores por defecto.
 * La contrasena nunca debe escribirse en el codigo.
 */
public class Conexion {

    private final String url;
    private final String usuario;
    private final String clave;

    public Conexion(String url, String usuario, String clave) {
        this.url = url;
        this.usuario = usuario;
        this.clave = clave;
    }

    /** Configuracion normal del sistema. */
    public static Conexion desdeConfiguracion() {
        Properties p = new Properties();
        Path archivo = Path.of("db.properties");
        if (Files.exists(archivo)) {
            try (InputStream in = Files.newInputStream(archivo)) {
                p.load(in);
            } catch (IOException e) {
                throw new IllegalStateException("No se pudo leer db.properties: " + e.getMessage(), e);
            }
        }
        return new Conexion(
                valor("SEMVA_DB_URL", p, "url", "jdbc:postgresql://localhost:5432/semva"),
                valor("SEMVA_DB_USER", p, "usuario", "semva"),
                valor("SEMVA_DB_PASSWORD", p, "clave", ""));
    }

    private static String valor(String variableEntorno, Properties p, String clavePropiedad, String porDefecto) {
        String entorno = System.getenv(variableEntorno);
        if (entorno != null && !entorno.isBlank()) {
            return entorno;
        }
        return p.getProperty(clavePropiedad, porDefecto);
    }

    public Connection abrir() throws SQLException {
        return DriverManager.getConnection(url, usuario, clave);
    }

    public String getUrl() {
        return url;
    }
}
