package semva.visualizacion;

import semva.adquisicion.SimuladorSensores;
import semva.alertas.NotificadorAlertas;
import semva.alertas.ServicioAlertas;
import semva.almacenamiento.AlertaRepositorio;
import semva.almacenamiento.BaseDatos;
import semva.almacenamiento.Conexion;
import semva.almacenamiento.LecturaRepositorio;
import semva.almacenamiento.UmbralRepositorio;
import semva.almacenamiento.VariableRepositorio;
import semva.modelo.Lectura;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Random;

/**
 * Carga datos de ejemplo para ver los graficos sin esperar al ESP32: lecturas simuladas de los
 * ultimos dias (con algunos valores anomalos) y sus alertas. Guarda en la base configurada en
 * db.properties, asi que use SOLO en su base de desarrollo, no en datos reales.
 *
 *   --dias 2       cuantos dias hacia atras (por defecto 2)
 *   --cada 30      minutos entre lecturas (por defecto 30)
 *   --nodos 5      cantidad de nodos (por defecto 5)
 *
 * Ejecucion (desde la carpeta backend):
 *   mvn compile exec:java -Dexec.mainClass=semva.visualizacion.CargarDatosDemo
 * Se puede repetir: las lecturas con el mismo nodo, variable y fecha-hora no se duplican.
 */
public class CargarDatosDemo {

    public static void main(String[] args) {
        int dias = 2;
        int cadaMinutos = 30;
        int nodos = 5;
        for (int i = 0; i + 1 < args.length; i += 2) {
            switch (args[i]) {
                case "--dias" -> dias = Integer.parseInt(args[i + 1]);
                case "--cada" -> cadaMinutos = Integer.parseInt(args[i + 1]);
                case "--nodos" -> nodos = Integer.parseInt(args[i + 1]);
                default -> {
                    System.err.println("Opcion desconocida: " + args[i]);
                    System.exit(1);
                }
            }
        }

        Conexion conexion = Conexion.desdeConfiguracion();
        System.out.println("Cargando datos de ejemplo en: " + conexion.getUrl());
        new BaseDatos(conexion).inicializar();

        UmbralRepositorio umbrales = new UmbralRepositorio(conexion);
        if (umbrales.obtener(1).isEmpty()) {
            umbrales.guardar(1, new BigDecimal("18"), new BigDecimal("35"));   // Temperatura
        }
        if (umbrales.obtener(2).isEmpty()) {
            umbrales.guardar(2, new BigDecimal("40"), new BigDecimal("85"));   // Humedad
        }

        LecturaRepositorio lecturas = new LecturaRepositorio(conexion);
        // Notificador vacio: no se imprime cada alerta (son cientos)
        ServicioAlertas alertas = new ServicioAlertas(umbrales, new VariableRepositorio(conexion),
                new AlertaRepositorio(conexion), resultado -> { });
        SimuladorSensores simulador = new SimuladorSensores(nodos, 0.04, new Random(2026));

        LocalDateTime fin = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);
        LocalDateTime instante = fin.minusDays(dias);
        int guardadas = 0;
        int conAlerta = 0;
        while (!instante.isAfter(fin)) {
            for (Lectura l : simulador.generar(instante)) {
                var guardada = lecturas.guardar(l);
                if (guardada.isPresent()) {
                    guardadas++;
                    if (alertas.procesar(guardada.get()).hayAlerta()) {
                        conAlerta++;
                    }
                }
            }
            instante = instante.plusMinutes(cadaMinutos);
        }
        System.out.println("Lecturas guardadas: " + guardadas + " (alertas generadas: " + conAlerta + ")");
        System.out.println("Ahora ejecute la visualizacion y abra http://localhost:8081");
    }
}
