package semva.adquisicion;

/** El mensaje recibido no tiene el formato comun de lectura. */
public class FormatoLecturaException extends RuntimeException {

    public FormatoLecturaException(String mensaje) {
        super(mensaje);
    }
}
