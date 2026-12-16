package semva.almacenamiento;

import semva.modelo.Cedula;
import semva.modelo.Rol;
import semva.modelo.Usuario;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/** Guarda usuarios y comprueba su contraseña al iniciar sesión. */
public class UsuarioRepositorio {

    private final Conexion conexion;

    public UsuarioRepositorio(Conexion conexion) {
        this.conexion = conexion;
    }

    /** Nombre de usuario válido: 3 a 30 caracteres entre letras, números, punto, guion y guion bajo. */
    private static final Pattern NOMBRE_USUARIO = Pattern.compile("[A-Za-z0-9_.-]{3,30}");

    /** Crea un usuario sin cédula (usuarios iniciales de demostración). */
    public Usuario crear(String nombreUsuario, String nombreCompleto, Rol rol, char[] clave) {
        return crear(nombreUsuario, nombreCompleto, null, rol, clave);
    }

    /**
     * Crea un usuario. Lanza IllegalArgumentException si un dato no es válido y AlmacenamientoException
     * si el nombre de usuario o la cédula ya existen.
     */
    public Usuario crear(String nombreUsuario, String nombreCompleto, String cedula, Rol rol, char[] clave) {
        return crear(nombreUsuario, nombreCompleto, cedula, null, null, rol, clave);
    }

    /** Igual que el anterior, con correo y área (opcionales). */
    public Usuario crear(String nombreUsuario, String nombreCompleto, String cedula, String correo, String area,
                         Rol rol, char[] clave) {
        try {
            if (nombreUsuario == null || !NOMBRE_USUARIO.matcher(nombreUsuario.trim()).matches()) {
                throw new IllegalArgumentException("El usuario debe tener de 3 a 30 caracteres: letras, números, "
                        + "punto, guion o guion bajo (sin espacios)");
            }
            validarNombre(nombreCompleto);
            String ced = normalizarCedula(cedula);
            String mail = normalizarCorreo(correo);
            String are = normalizarArea(area);
            if (rol == null) {
                throw new IllegalArgumentException("Elige el rol del usuario");
            }
            validarClave(clave);
            String sql = "INSERT INTO usuario (nombre_usuario, nombre_completo, rol, clave_hash, cedula, correo, area) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING id_usuario";
            try (Connection c = conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, nombreUsuario.trim());
                ps.setString(2, nombreCompleto.trim());
                ps.setString(3, rol.name());
                ps.setString(4, Contrasenas.cifrar(clave));
                ps.setString(5, ced);
                ps.setString(6, mail);
                ps.setString(7, are);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    return new Usuario(rs.getInt(1), nombreUsuario.trim(), nombreCompleto.trim(), rol, true, ced, mail, are);
                }
            } catch (SQLException e) {
                throw traducir(e, nombreUsuario.trim(), "No se pudo crear el usuario: ");
            }
        } finally {
            Contrasenas.borrar(clave);
        }
    }

    private static void validarNombre(String nombreCompleto) {
        if (nombreCompleto == null || nombreCompleto.isBlank() || nombreCompleto.trim().length() > 80) {
            throw new IllegalArgumentException("Escribe el nombre completo (máximo 80 caracteres)");
        }
    }

    private static final Pattern CORREO = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    /** Devuelve el correo en minúsculas, o null si no se escribió; lanza IllegalArgumentException si no es válido. */
    private static String normalizarCorreo(String correo) {
        if (correo == null || correo.isBlank()) {
            return null;
        }
        String c = correo.trim().toLowerCase();
        if (c.length() > 100 || !CORREO.matcher(c).matches()) {
            throw new IllegalArgumentException("El correo no es válido (ejemplo: nombre@dominio.com)");
        }
        return c;
    }

    /** Devuelve el área sin espacios sobrantes, o null si no se escribió (máximo 60 caracteres). */
    private static String normalizarArea(String area) {
        if (area == null || area.isBlank()) {
            return null;
        }
        String a = area.trim();
        if (a.length() > 60) {
            throw new IllegalArgumentException("El área puede tener máximo 60 caracteres");
        }
        return a;
    }

    /** Devuelve la cédula sin espacios, o null si no se escribió; lanza IllegalArgumentException si no es válida. */
    private static String normalizarCedula(String cedula) {
        if (cedula == null || cedula.isBlank()) {
            return null;
        }
        String c = cedula.trim();
        if (!Cedula.esValida(c)) {
            throw new IllegalArgumentException("La cédula no es válida: debe tener 10 dígitos de una cédula ecuatoriana");
        }
        return c;
    }

    private static AlmacenamientoException traducir(SQLException e, String usuario, String prefijo) {
        if ("23505".equals(e.getSQLState())) {
            String detalle = String.valueOf(e.getMessage());
            if (detalle.contains("uq_usuario_cedula")) {
                return new AlmacenamientoException("Ya existe un usuario con esa cédula", e);
            }
            return new AlmacenamientoException("Ya existe el usuario '" + usuario + "'", e);
        }
        return new AlmacenamientoException(prefijo + e.getMessage(), e);
    }

    /** Una contraseña válida tiene al menos 8 caracteres, con al menos una letra y un número. */
    public static void validarClave(char[] clave) {
        boolean letra = false;
        boolean numero = false;
        if (clave != null) {
            for (char c : clave) {
                letra |= Character.isLetter(c);
                numero |= Character.isDigit(c);
            }
        }
        if (clave == null || clave.length < 8 || !letra || !numero) {
            throw new IllegalArgumentException("La contraseña debe tener al menos 8 caracteres, con letras y números");
        }
    }

    public Optional<Usuario> obtener(int id) {
        String sql = "SELECT id_usuario, nombre_usuario, nombre_completo, rol, activo, cedula, correo, area FROM usuario WHERE id_usuario = ?";
        try (Connection c = conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(leer(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new AlmacenamientoException("No se pudo consultar el usuario: " + e.getMessage(), e);
        }
    }

    /**
     * Guarda los cambios de un usuario: nombre, cédula (puede quedar vacía), rol y si la cuenta está activa.
     * Lanza IllegalArgumentException si un dato no es válido o el usuario no existe, y AlmacenamientoException
     * si la cédula ya la tiene otro usuario.
     */
    public void editar(int id, String nombreCompleto, String cedula, Rol rol, boolean activo) {
        Usuario actual = obtener(id).orElseThrow(() -> new IllegalArgumentException("No existe el usuario"));
        editar(id, nombreCompleto, cedula, actual.correo(), actual.area(), rol, activo);
    }

    /** Igual que el anterior, y también guarda el correo y el área (vacíos = sin dato). */
    public void editar(int id, String nombreCompleto, String cedula, String correo, String area, Rol rol, boolean activo) {
        validarNombre(nombreCompleto);
        String ced = normalizarCedula(cedula);
        String mail = normalizarCorreo(correo);
        String are = normalizarArea(area);
        if (rol == null) {
            throw new IllegalArgumentException("Elige el rol del usuario");
        }
        String sql = "UPDATE usuario SET nombre_completo = ?, cedula = ?, correo = ?, area = ?, rol = ?, activo = ? WHERE id_usuario = ?";
        try (Connection c = conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, nombreCompleto.trim());
            ps.setString(2, ced);
            ps.setString(3, mail);
            ps.setString(4, are);
            ps.setString(5, rol.name());
            ps.setBoolean(6, activo);
            ps.setInt(7, id);
            if (ps.executeUpdate() == 0) {
                throw new IllegalArgumentException("No existe el usuario");
            }
        } catch (SQLException e) {
            throw traducir(e, "", "No se pudo actualizar el usuario: ");
        }
    }

    private void actualizarClave(int id, String hash) {
        try (Connection c = conexion.abrir();
             PreparedStatement ps = c.prepareStatement("UPDATE usuario SET clave_hash = ? WHERE id_usuario = ?")) {
            ps.setString(1, hash);
            ps.setInt(2, id);
            if (ps.executeUpdate() == 0) {
                throw new IllegalArgumentException("No existe el usuario");
            }
        } catch (SQLException e) {
            throw new AlmacenamientoException("No se pudo cambiar la contraseña: " + e.getMessage(), e);
        }
    }

    /**
     * Cambia la contraseña de un usuario. Devuelve false si la contraseña actual no es correcta; lanza
     * IllegalArgumentException si la nueva no cumple las reglas.
     */
    public boolean cambiarClave(int id, char[] actual, char[] nueva) {
        try {
            validarClave(nueva);
            String sql = "SELECT clave_hash FROM usuario WHERE id_usuario = ?";
            String guardado;
            try (Connection c = conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalArgumentException("No existe el usuario");
                    }
                    guardado = rs.getString(1);
                }
            }
            if (!Contrasenas.verificar(actual, guardado)) {
                return false;
            }
            actualizarClave(id, Contrasenas.cifrar(nueva));
            return true;
        } catch (SQLException e) {
            throw new AlmacenamientoException("No se pudo cambiar la contraseña: " + e.getMessage(), e);
        } finally {
            Contrasenas.borrar(actual);
            Contrasenas.borrar(nueva);
        }
    }

    /**
     * Inicio de sesión: devuelve el usuario si el nombre y la contraseña son correctos y la cuenta está activa.
     * No dice cuál de los dos datos falló.
     */
    public Optional<Usuario> autenticar(String nombreUsuario, char[] clave) {
        if (nombreUsuario == null || nombreUsuario.isBlank() || clave == null) {
            Contrasenas.borrar(clave);
            return Optional.empty();
        }
        String sql = "SELECT id_usuario, nombre_usuario, nombre_completo, rol, activo, cedula, correo, area, clave_hash "
                + "FROM usuario WHERE lower(nombre_usuario) = lower(?)";
        try (Connection c = conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, nombreUsuario.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Usuario u = leer(rs);
                boolean correcta = Contrasenas.verificar(clave, rs.getString("clave_hash"));
                return correcta && u.activo() ? Optional.of(u) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new AlmacenamientoException("No se pudo comprobar el usuario: " + e.getMessage(), e);
        } finally {
            Contrasenas.borrar(clave);
        }
    }

    public List<Usuario> listar() {
        String sql = "SELECT id_usuario, nombre_usuario, nombre_completo, rol, activo, cedula, correo, area FROM usuario ORDER BY id_usuario";
        try (Connection c = conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Usuario> lista = new ArrayList<>();
            while (rs.next()) {
                lista.add(leer(rs));
            }
            return lista;
        } catch (SQLException e) {
            throw new AlmacenamientoException("No se pudieron consultar los usuarios: " + e.getMessage(), e);
        }
    }

    public int contar() {
        try (Connection c = conexion.abrir(); PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM usuario");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw new AlmacenamientoException("No se pudo contar los usuarios: " + e.getMessage(), e);
        }
    }

    /** Si todavía no hay ningún usuario, crea uno de cada rol (contraseñas iniciales en docs/usuarios.md). */
    public void crearIniciales() {
        if (contar() > 0) {
            return;
        }
        crear("admin", "Administrador del sistema", Rol.ADMINISTRADOR, "Admin2026*".toCharArray());
        crear("tecnico", "Técnico agrícola", Rol.TECNICO, "Tecnico2026*".toCharArray());
        crear("consulta", "Usuario de consulta", Rol.CONSULTA, "Consulta2026*".toCharArray());
    }

    private static Usuario leer(ResultSet rs) throws SQLException {
        return new Usuario(rs.getInt("id_usuario"), rs.getString("nombre_usuario"), rs.getString("nombre_completo"),
                Rol.valueOf(rs.getString("rol")), rs.getBoolean("activo"), rs.getString("cedula"),
                rs.getString("correo"), rs.getString("area"));
    }
}
