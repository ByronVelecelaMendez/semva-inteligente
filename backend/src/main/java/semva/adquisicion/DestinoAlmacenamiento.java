package semva.adquisicion;

import semva.almacenamiento.LecturaRepositorio;
import semva.modelo.Lectura;

/**
 * Destino PROVISIONAL para la fase 1 del plan ("una lectura simulada se guarda
 * en la base"): guarda la lectura directamente con el repositorio de
 * almacenamiento. Cuando el modulo de procesamiento este listo, se reemplaza por
 * su implementacion de {@link DestinoLecturas}, que valida antes de guardar.
 */
public class DestinoAlmacenamiento implements DestinoLecturas {

    private final LecturaRepositorio repositorio;
    private final DestinoConsola consola;
    private long guardadas;
    private long duplicadas;

    public DestinoAlmacenamiento(LecturaRepositorio repositorio) {
        this(repositorio, false);
    }

    /** Con mostrarEnConsola = true tambien muestra cada lectura, como {@link DestinoConsola}. */
    public DestinoAlmacenamiento(LecturaRepositorio repositorio, boolean mostrarEnConsola) {
        this.repositorio = repositorio;
        this.consola = mostrarEnConsola ? new DestinoConsola() : null;
    }

    @Override
    public synchronized void recibir(Lectura lectura) {
        if (consola != null) {
            consola.recibir(lectura);
        }
        if (repositorio.guardar(lectura).isPresent()) {
            guardadas++;
        } else {
            duplicadas++;
            System.out.println("[Adquisicion] Lectura duplicada, no se guardo: " + lectura);
        }
    }

    public synchronized long guardadas() { return guardadas; }
    public synchronized long duplicadas() { return duplicadas; }
}
