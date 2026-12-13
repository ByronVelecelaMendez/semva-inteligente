package semva.adquisicion;

import semva.modelo.Lectura;

/** Destino de prueba: solo muestra cada lectura por consola. */
public class DestinoConsola implements DestinoLecturas {

    @Override
    public void recibir(Lectura l) {
        VariableAmbiental v = VariableAmbiental.porId(l.idVariable());
        System.out.printf("[Adquisicion] nodo %d | %-11s | %10s %-3s | %s%n",
                l.idNodo(), v.nombre(), l.valor().toPlainString(), v.unidad(), l.fechaHora());
    }
}
