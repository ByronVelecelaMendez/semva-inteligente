package semva.almacenamiento;

/** Error al leer o escribir en la base de datos, con un mensaje comprensible (RNF-01). */
public class AlmacenamientoException extends RuntimeException {
    public AlmacenamientoException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
