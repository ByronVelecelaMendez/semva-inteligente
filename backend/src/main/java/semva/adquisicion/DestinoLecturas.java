package semva.adquisicion;

import semva.modelo.Lectura;

/**
 * Punto de entrega de la adquisicion. Cada lectura (simulada o del ESP32) se
 * entrega aqui en el formato comun: id_nodo, id_variable, valor y fecha_hora.
 *
 * El modulo de procesamiento implementa esta interfaz para recibir las lecturas,
 * validarlas (ALG-01) y continuar el flujo. Mientras tanto se pueden usar
 * {@link DestinoConsola} o {@link DestinoAlmacenamiento}.
 */
@FunctionalInterface
public interface DestinoLecturas {

    void recibir(Lectura lectura);
}
