package semva.almacenamiento;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import semva.modelo.Rol;
import semva.modelo.Usuario;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/** Pruebas del inicio de sesión. Usan la base semva_test; si no hay conexión, se omiten. */
class UsuarioRepositorioTest {

    static Conexion conexion;
    static UsuarioRepositorio usuarios;

    @BeforeAll
    static void preparar() {
        String url = System.getenv().getOrDefault("SEMVA_TEST_DB_URL", "jdbc:postgresql://localhost:5432/semva_test");
        String usuario = System.getenv().getOrDefault("SEMVA_TEST_DB_USER", "semva");
        String clave = System.getenv().getOrDefault("SEMVA_TEST_DB_PASSWORD", "");
        conexion = new Conexion(url, usuario, clave);
        boolean disponible;
        String motivo = "";
        try (Connection c = conexion.abrir()) {
            disponible = true;
        } catch (Exception e) {
            disponible = false;
            motivo = e.getMessage();
        }
        Assumptions.assumeTrue(disponible, "No hay base de datos de pruebas disponible: " + motivo);
        new BaseDatos(conexion).inicializar();
        usuarios = new UsuarioRepositorio(conexion);
    }

    @BeforeEach
    void limpiar() throws Exception {
        try (Connection c = conexion.abrir();
             PreparedStatement ps = c.prepareStatement("DELETE FROM usuario WHERE nombre_usuario LIKE 'prueba_%'")) {
            ps.executeUpdate();
        }
    }

    @Test
    void creaUsuarioYEntraConSuContrasena() {
        Usuario creado = usuarios.crear("prueba_ana", "Ana Prueba", Rol.TECNICO, "Secreta-123".toCharArray());
        assertEquals(Rol.TECNICO, creado.rol());
        Optional<Usuario> entra = usuarios.autenticar("prueba_ana", "Secreta-123".toCharArray());
        assertTrue(entra.isPresent());
        assertEquals("Ana Prueba", entra.get().nombreCompleto());
    }

    @Test
    void contrasenaIncorrectaOUsuarioInexistenteNoEntran() {
        usuarios.crear("prueba_luis", "Luis Prueba", Rol.CONSULTA, "Secreta-123".toCharArray());
        assertTrue(usuarios.autenticar("prueba_luis", "otra-clave".toCharArray()).isEmpty());
        assertTrue(usuarios.autenticar("prueba_nadie", "Secreta-123".toCharArray()).isEmpty());
        assertTrue(usuarios.autenticar("", "Secreta-123".toCharArray()).isEmpty());
    }

    @Test
    void elNombreDeUsuarioNoDistingueMayusculas() {
        usuarios.crear("prueba_Marta", "Marta Prueba", Rol.ADMINISTRADOR, "Secreta-123".toCharArray());
        assertTrue(usuarios.autenticar("PRUEBA_MARTA", "Secreta-123".toCharArray()).isPresent());
    }

    @Test
    void noPermiteUsuariosRepetidosNiContrasenasCortas() {
        usuarios.crear("prueba_rep", "Uno", Rol.CONSULTA, "Secreta-123".toCharArray());
        assertThrows(AlmacenamientoException.class,
                () -> usuarios.crear("PRUEBA_REP", "Dos", Rol.CONSULTA, "Secreta-456".toCharArray()));
        assertThrows(IllegalArgumentException.class,
                () -> usuarios.crear("prueba_corta", "Tres", Rol.CONSULTA, "corta".toCharArray()));
    }

    @Test
    void laBaseTieneLosTresUsuariosIniciales() {
        assertTrue(usuarios.autenticar("admin", "Admin2026*".toCharArray()).isPresent());
        assertEquals(Rol.TECNICO, usuarios.autenticar("tecnico", "Tecnico2026*".toCharArray()).orElseThrow().rol());
        assertEquals(Rol.CONSULTA, usuarios.autenticar("consulta", "Consulta2026*".toCharArray()).orElseThrow().rol());
    }

    @Test
    void editaElRolLosDatosYDesactivaLaCuenta() {
        Usuario u = usuarios.crear("prueba_rol", "Rol Prueba", "1710034065", Rol.CONSULTA, "Secreta-123".toCharArray());
        assertEquals("1710034065", u.cedula());
        usuarios.editar(u.id(), "Rol Cambiado", "0926687856", Rol.TECNICO, true);
        Usuario editado = usuarios.obtener(u.id()).orElseThrow();
        assertEquals(Rol.TECNICO, editado.rol());
        assertEquals("Rol Cambiado", editado.nombreCompleto());
        assertEquals("0926687856", editado.cedula());
        usuarios.editar(u.id(), "Rol Cambiado", "0926687856", Rol.TECNICO, false);
        assertTrue(usuarios.autenticar("prueba_rol", "Secreta-123".toCharArray()).isEmpty());
        usuarios.editar(u.id(), "Rol Cambiado", "0926687856", Rol.TECNICO, true);
        assertTrue(usuarios.autenticar("prueba_rol", "Secreta-123".toCharArray()).isPresent());
    }

    @Test
    void noPermiteCedulasInvalidasNiRepetidas() {
        usuarios.crear("prueba_ced1", "Uno", "1713175071", Rol.CONSULTA, "Secreta-123".toCharArray());
        assertThrows(IllegalArgumentException.class,
                () -> usuarios.crear("prueba_ced2", "Dos", "1234567890", Rol.CONSULTA, "Secreta-123".toCharArray()));
        assertThrows(AlmacenamientoException.class,
                () -> usuarios.crear("prueba_ced3", "Tres", "1713175071", Rol.CONSULTA, "Secreta-123".toCharArray()));
    }

    @Test
    void guardaCorreoYAreaYValidaElCorreo() {
        Usuario u = usuarios.crear("prueba_mail", "Mail Prueba", null, "Prueba@Correo.com", "Procesamiento",
                Rol.CONSULTA, "Secreta-123".toCharArray());
        assertEquals("prueba@correo.com", usuarios.obtener(u.id()).orElseThrow().correo());
        assertEquals("Procesamiento", usuarios.obtener(u.id()).orElseThrow().area());
        usuarios.editar(u.id(), "Mail Prueba", null, "", "", Rol.CONSULTA, true);
        assertNull(usuarios.obtener(u.id()).orElseThrow().correo());
        assertThrows(IllegalArgumentException.class,
                () -> usuarios.crear("prueba_mail2", "Dos", null, "sin-arroba", null, Rol.CONSULTA, "Secreta-123".toCharArray()));
    }

    @Test
    void cambiaLaContrasenaSoloConLaActualCorrecta() {
        Usuario u = usuarios.crear("prueba_clave", "Clave Prueba", Rol.CONSULTA, "Secreta-123".toCharArray());
        assertFalse(usuarios.cambiarClave(u.id(), "equivocada1".toCharArray(), "Nueva-2026x".toCharArray()));
        assertTrue(usuarios.cambiarClave(u.id(), "Secreta-123".toCharArray(), "Nueva-2026x".toCharArray()));
        assertTrue(usuarios.autenticar("prueba_clave", "Nueva-2026x".toCharArray()).isPresent());
        assertTrue(usuarios.autenticar("prueba_clave", "Secreta-123".toCharArray()).isEmpty());
        assertThrows(IllegalArgumentException.class,
                () -> usuarios.cambiarClave(u.id(), "Nueva-2026x".toCharArray(), "sololetras".toCharArray()));
    }

    @Test
    void validaElNombreDeUsuarioYLaContrasena() {
        assertThrows(IllegalArgumentException.class,
                () -> usuarios.crear("prueba con espacio", "Nombre", Rol.CONSULTA, "Secreta-123".toCharArray()));
        assertThrows(IllegalArgumentException.class,
                () -> usuarios.crear("prueba_sinnum", "Nombre", Rol.CONSULTA, "sololetras".toCharArray()));
    }
}
