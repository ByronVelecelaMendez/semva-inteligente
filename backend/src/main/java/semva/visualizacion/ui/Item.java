package semva.visualizacion.ui;

/** Elemento de un combo: guarda el valor (id) y muestra un texto. */
record Item<T>(T valor, String texto) {
    @Override
    public String toString() {
        return texto;
    }
}
