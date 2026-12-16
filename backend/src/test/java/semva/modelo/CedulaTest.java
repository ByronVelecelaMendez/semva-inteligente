package semva.modelo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pruebas de la validación de la cédula ecuatoriana (no necesitan base de datos). */
class CedulaTest {

    @Test
    void aceptaCedulasConDigitoVerificadorCorrecto() {
        assertTrue(Cedula.esValida("1710034065"));
        assertTrue(Cedula.esValida("0926687856"));
        assertTrue(Cedula.esValida("1713175071"));
    }

    @Test
    void rechazaCedulasIncorrectas() {
        assertFalse(Cedula.esValida("1710034064"));   // dígito verificador
        assertFalse(Cedula.esValida("1234567890"));
        assertFalse(Cedula.esValida("9910034065"));   // provincia inexistente
        assertFalse(Cedula.esValida("171003406"));    // muy corta
        assertFalse(Cedula.esValida("17100340650"));  // muy larga
        assertFalse(Cedula.esValida("17100A4065"));   // no es numérica
        assertFalse(Cedula.esValida(null));
        assertFalse(Cedula.esValida(""));
    }
}
