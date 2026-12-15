package semva.adquisicion;

/**
 * Medicion del plan asignada a adquisicion: uso de memoria del sistema durante
 * la recepcion continua de lecturas. Toma muestras de la memoria usada del heap
 * de Java y guarda el minimo, el maximo y el promedio.
 */
public class MonitorMemoria {

    private static final double MB = 1024.0 * 1024.0;

    private final Runtime runtime = Runtime.getRuntime();
    private long muestras;
    private long sumaBytes;
    private long minimoBytes = Long.MAX_VALUE;
    private long maximoBytes;

    /** Toma una muestra y devuelve la memoria usada en MB. */
    public synchronized double muestrear() {
        long usada = runtime.totalMemory() - runtime.freeMemory();
        muestras++;
        sumaBytes += usada;
        minimoBytes = Math.min(minimoBytes, usada);
        maximoBytes = Math.max(maximoBytes, usada);
        return usada / MB;
    }

    public synchronized long muestras() { return muestras; }
    public synchronized double minimoMb() { return muestras == 0 ? 0 : minimoBytes / MB; }
    public synchronized double maximoMb() { return maximoBytes / MB; }
    public synchronized double promedioMb() { return muestras == 0 ? 0 : sumaBytes / MB / muestras; }

    public synchronized String resumen() {
        return String.format("Memoria usada (heap): min %.2f MB, prom %.2f MB, max %.2f MB en %d muestras (heap maximo %.0f MB)",
                minimoMb(), promedioMb(), maximoMb(), muestras, runtime.maxMemory() / MB);
    }
}
