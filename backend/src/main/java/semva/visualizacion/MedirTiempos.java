package semva.visualizacion;

import semva.almacenamiento.BaseDatos;
import semva.almacenamiento.Conexion;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Mide cuanto tardan la consulta C-01, el reporte R-01 y el dashboard con un periodo corto
 * (la ultima hora de datos) y uno largo (todos los datos). Sirve para la tabla de
 * "Pruebas y mediciones" del plan.
 *
 * mvn compile exec:java "-Dexec.mainClass=semva.visualizacion.MedirTiempos" "-Dexec.args=--repeticiones 5"
 */
public final class MedirTiempos {

    private MedirTiempos() { }

    public static void main(String[] args) {
        int repeticiones = 5;
        for (int i = 0; i < args.length - 1; i++) {
            if (args[i].equals("--repeticiones")) {
                repeticiones = Integer.parseInt(args[i + 1]);
            }
        }
        Conexion conexion = Conexion.desdeConfiguracion();
        new BaseDatos(conexion).inicializar();
        ServicioVisualizacion s = new ServicioVisualizacion(conexion);
        LocalDateTime[] todo = s.periodoGuardado();
        if (todo[0] == null) {
            System.out.println("No hay lecturas guardadas. Cargue datos antes de medir (CargarDatosDemo).");
            return;
        }
        LocalDateTime[][] periodos = {{todo[1].minusHours(1), todo[1]}, {todo[0], todo[1]}};
        String[] nombres = {"Corto (1 hora)", "Largo (todo)"};
        int idVar = s.variables().get(0).id();
        int idX = idVar;
        int idY = s.variables().size() > 1 ? s.variables().get(1).id() : idVar;

        System.out.println("Repeticiones por medicion: " + repeticiones + " (se descarta una de calentamiento)");
        System.out.printf("%-14s %-16s %10s %10s %10s %10s%n", "Pantalla", "Periodo", "Lecturas", "Min ms", "Prom ms", "Max ms");
        for (int p = 0; p < periodos.length; p++) {
            LocalDateTime d = periodos[p][0];
            LocalDateTime h = periodos[p][1];
            FiltroConsulta f = new FiltroConsulta(d, h, null, null);
            medir("Consulta C-01", nombres[p], repeticiones, () -> s.consultar(f).size());
            medir("Reporte R-01", nombres[p], repeticiones, () -> (int) s.reporte(d, h, null).totalLecturas());
            medir("Dashboard", nombres[p], repeticiones, () -> (int) s.dashboard(d, h, null, idVar, idX, idY).totalLecturas());
        }
    }

    private static void medir(String pantalla, String periodo, int repeticiones, Supplier<Integer> accion) {
        int lecturas = accion.get(); // calentamiento
        List<Double> tiempos = new ArrayList<>();
        for (int i = 0; i < repeticiones; i++) {
            long inicio = System.nanoTime();
            accion.get();
            tiempos.add((System.nanoTime() - inicio) / 1_000_000.0);
        }
        double min = tiempos.stream().mapToDouble(Double::doubleValue).min().orElse(0);
        double max = tiempos.stream().mapToDouble(Double::doubleValue).max().orElse(0);
        double prom = tiempos.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        System.out.printf("%-14s %-16s %10d %10.1f %10.1f %10.1f%n", pantalla, periodo, lecturas, min, prom, max);
    }
}
