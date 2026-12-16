package semva.almacenamiento;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/** Crea las tablas y los datos iniciales ejecutando db/schema.sql (se puede repetir sin problema). */
public class BaseDatos {

    private final Conexion conexion;

    public BaseDatos(Conexion conexion) {
        this.conexion = conexion;
    }

    public void inicializar() {
        String script = leerScript();
        try (Connection c = conexion.abrir(); Statement st = c.createStatement()) {
            st.execute(script);
        } catch (SQLException e) {
            throw new AlmacenamientoException("No se pudo crear el esquema de la base de datos: " + e.getMessage(), e);
        }
        new UsuarioRepositorio(conexion).crearIniciales();
    }

    private String leerScript() {
        try (InputStream in = BaseDatos.class.getResourceAsStream("/db/schema.sql")) {
            if (in == null) {
                throw new IllegalStateException("No se encontro db/schema.sql en los recursos");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer db/schema.sql", e);
        }
    }
}
