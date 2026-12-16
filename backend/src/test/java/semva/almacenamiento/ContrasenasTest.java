package semva.almacenamiento;

import org.junit.jupiter.api.Test;
import semva.modelo.Rol;

import static org.junit.jupiter.api.Assertions.*;

/** Pruebas de las contraseñas cifradas y de los permisos por rol (no necesitan base de datos). */
class ContrasenasTest {

    @Test
    void laContrasenaCorrectaSeVerifica() {
        String guardado = Contrasenas.cifrar("Clave-Segura-1".toCharArray());
        assertTrue(Contrasenas.verificar("Clave-Segura-1".toCharArray(), guardado));
    }

    @Test
    void unaContrasenaIncorrectaNoSeVerifica() {
        String guardado = Contrasenas.cifrar("Clave-Segura-1".toCharArray());
        assertFalse(Contrasenas.verificar("clave-segura-1".toCharArray(), guardado));
        assertFalse(Contrasenas.verificar("".toCharArray(), guardado));
    }

    @Test
    void elTextoGuardadoNoContieneLaContrasena() {
        String guardado = Contrasenas.cifrar("Clave-Segura-1".toCharArray());
        assertFalse(guardado.contains("Clave-Segura-1"));
        assertTrue(guardado.startsWith("pbkdf2$"));
    }

    @Test
    void dosCifradosDeLaMismaContrasenaSonDistintos() {
        String a = Contrasenas.cifrar("Clave-Segura-1".toCharArray());
        String b = Contrasenas.cifrar("Clave-Segura-1".toCharArray());
        assertNotEquals(a, b);   // cada uno tiene su propia sal
    }

    @Test
    void textosGuardadosDanadosNoVerifican() {
        assertFalse(Contrasenas.verificar("x".toCharArray(), null));
        assertFalse(Contrasenas.verificar("x".toCharArray(), "texto-sin-formato"));
        assertFalse(Contrasenas.verificar("x".toCharArray(), "pbkdf2$abc$@@$@@"));
    }

    @Test
    void permisosPorRol() {
        assertTrue(Rol.ADMINISTRADOR.puedeRegistrarLecturas());
        assertTrue(Rol.ADMINISTRADOR.puedeConfigurarUmbrales());
        assertTrue(Rol.TECNICO.puedeRegistrarLecturas());
        assertFalse(Rol.TECNICO.puedeConfigurarUmbrales());
        assertFalse(Rol.CONSULTA.puedeRegistrarLecturas());
        assertFalse(Rol.CONSULTA.puedeConfigurarUmbrales());
        assertTrue(Rol.ADMINISTRADOR.puedeGestionarUsuarios());
        assertFalse(Rol.TECNICO.puedeGestionarUsuarios());
        assertFalse(Rol.CONSULTA.puedeGestionarUsuarios());
    }
}
