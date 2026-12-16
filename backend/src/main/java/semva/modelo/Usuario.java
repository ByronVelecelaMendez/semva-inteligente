package semva.modelo;

/** Persona que entra al sistema (tabla USUARIO). La contraseña nunca se guarda aquí. Cédula, correo y área pueden ser null. */
public record Usuario(Integer id, String nombreUsuario, String nombreCompleto, Rol rol, boolean activo, String cedula,
                      String correo, String area) {

    public Usuario(Integer id, String nombreUsuario, String nombreCompleto, Rol rol, boolean activo, String cedula) {
        this(id, nombreUsuario, nombreCompleto, rol, activo, cedula, null, null);
    }

    public Usuario(Integer id, String nombreUsuario, String nombreCompleto, Rol rol, boolean activo) {
        this(id, nombreUsuario, nombreCompleto, rol, activo, null, null, null);
    }
}
