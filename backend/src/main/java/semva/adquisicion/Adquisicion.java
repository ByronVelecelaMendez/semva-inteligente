package semva.adquisicion;

import semva.almacenamiento.BaseDatos;
import semva.almacenamiento.Conexion;
import semva.modelo.Lectura;
import semva.procesamiento.DestinoProcesamiento;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.CountDownLatch;

/**
 * Punto de entrada del modulo de adquisicion. Modos:
 *
 *   simulador  Genera lecturas simuladas y las entrega al destino.
 *              --nodos 5  --intervalo 3 (segundos)  --ciclos 10 (0 = sin fin)
 *              --anomalias 0.1 (probabilidad de valores fuera de lo normal)
 *   servidor   Espera las lecturas del ESP32 por Wi-Fi (POST /lecturas).
 *              --puerto 8080
 *   memoria    Medicion del plan: memoria usada durante la recepcion continua
 *              de 100, 1.000 y 10.000 lecturas por HTTP.
 *
 * Con --guardar cada lectura pasa por el modulo de procesamiento (valida, guarda en
 * PostgreSQL y evalua las alertas); sin el, solo se muestran por consola.
 *
 * Ejemplos (desde la carpeta backend):
 *   mvn compile exec:java -Dexec.mainClass=semva.adquisicion.Adquisicion -Dexec.args="simulador --ciclos 5"
 *   mvn compile exec:java -Dexec.mainClass=semva.adquisicion.Adquisicion -Dexec.args="servidor --guardar"
 *   mvn compile exec:java -Dexec.mainClass=semva.adquisicion.Adquisicion -Dexec.args="memoria"
 */
public class Adquisicion {

    public static void main(String[] args) throws Exception {
        String modo = args.length > 0 && !args[0].startsWith("--") ? args[0] : "simulador";
        Map<String, String> op = opciones(args);
        switch (modo) {
            case "simulador" -> simulador(op);
            case "servidor" -> servidor(op);
            case "memoria" -> memoria();
            default -> {
                System.err.println("Modo desconocido: " + modo + ". Use simulador, servidor o memoria.");
                System.exit(1);
            }
        }
    }

    private static void simulador(Map<String, String> op) throws InterruptedException {
        int nodos = Integer.parseInt(op.getOrDefault("nodos", "5"));
        int intervalo = Integer.parseInt(op.getOrDefault("intervalo", "3"));
        int ciclos = Integer.parseInt(op.getOrDefault("ciclos", "10"));
        double anomalias = Double.parseDouble(op.getOrDefault("anomalias", "0"));
        DestinoLecturas destino = crearDestino(op);

        SimuladorSensores simulador = new SimuladorSensores(nodos, anomalias, new Random());
        System.out.println("Adquisicion simulada: " + nodos + " nodos, cada " + intervalo + " s"
                + (ciclos > 0 ? ", " + ciclos + " ciclos" : ", sin fin (Ctrl+C para salir)"));
        for (int i = 1; ciclos == 0 || i <= ciclos; i++) {
            for (Lectura l : simulador.generar(LocalDateTime.now())) {
                destino.recibir(l);
            }
            if (ciclos == 0 || i < ciclos) {
                Thread.sleep(intervalo * 1000L);
            }
        }
        if (destino instanceof DestinoProcesamiento d) {
            System.out.println("Procesadas: " + d.procesadas() + ", rechazadas: " + d.rechazadas());
        }
    }

    private static void servidor(Map<String, String> op) throws Exception {
        int puerto = Integer.parseInt(op.getOrDefault("puerto", "8080"));
        DestinoLecturas destino = crearDestino(op);
        ServidorAdquisicion servidor = new ServidorAdquisicion(puerto, destino);
        MonitorMemoria memoria = new MonitorMemoria();
        servidor.iniciar();
        System.out.println("Esperando lecturas del ESP32 en http://<IP de esta PC>:" + puerto + "/lecturas (Ctrl+C para salir)");
        CountDownLatch fin = new CountDownLatch(1);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            servidor.detener();
            System.out.println("\nLecturas recibidas: " + servidor.lecturasRecibidas()
                    + ", mensajes rechazados: " + servidor.mensajesRechazados());
            System.out.println(memoria.resumen());
            fin.countDown();
        }));
        while (fin.getCount() > 0) {
            memoria.muestrear();
            Thread.sleep(5000);
        }
    }

    /** Medicion de memoria durante la recepcion continua (tabla de pruebas del plan). */
    private static void memoria() throws Exception {
        System.out.println("Medicion de memoria del modulo de adquisicion (recepcion por HTTP)");
        System.out.println("| Lecturas | Tiempo (ms) | Memoria min (MB) | Memoria prom (MB) | Memoria max (MB) |");
        System.out.println("|---:|---:|---:|---:|---:|");
        HttpClient cliente = HttpClient.newHttpClient();
        for (int total : new int[] {100, 1_000, 10_000}) {
            MonitorMemoria memoria = new MonitorMemoria();
            ServidorAdquisicion servidor = new ServidorAdquisicion(0, l -> { });
            servidor.setMostrarEnConsola(false);
            servidor.iniciar();
            try {
                System.gc();
                SimuladorSensores sim = new SimuladorSensores(5, 0, new Random(1));
                URI uri = URI.create("http://localhost:" + servidor.puerto() + "/lecturas");
                LocalDateTime t = LocalDateTime.of(2026, 12, 14, 0, 0);
                long inicio = System.nanoTime();
                int enviadas = 0;
                while (enviadas < total) {
                    List<Lectura> lote = sim.generar(t);
                    lote = lote.subList(0, Math.min(lote.size(), total - enviadas));
                    HttpRequest req = HttpRequest.newBuilder(uri)
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString(LecturaJson.escribir(lote))).build();
                    HttpResponse<String> r = cliente.send(req, HttpResponse.BodyHandlers.ofString());
                    if (r.statusCode() != 200) {
                        throw new IllegalStateException("Respuesta inesperada: " + r.statusCode() + " " + r.body());
                    }
                    enviadas += lote.size();
                    t = t.plusSeconds(3);
                    memoria.muestrear();
                }
                long ms = (System.nanoTime() - inicio) / 1_000_000;
                System.out.printf("| %,d | %d | %.2f | %.2f | %.2f |%n", servidor.lecturasRecibidas(), ms,
                        memoria.minimoMb(), memoria.promedioMb(), memoria.maximoMb());
            } finally {
                servidor.detener();
            }
        }
        System.out.printf("Heap maximo de la JVM: %.0f MB%n", Runtime.getRuntime().maxMemory() / 1024.0 / 1024.0);
    }

    private static DestinoLecturas crearDestino(Map<String, String> op) {
        if (!op.containsKey("guardar")) {
            return new DestinoConsola();
        }
        Conexion conexion = Conexion.desdeConfiguracion();
        new BaseDatos(conexion).inicializar();
        System.out.println("Procesando y guardando lecturas en " + conexion.getUrl());
        return DestinoProcesamiento.conBaseDeDatos(conexion);
    }

    private static Map<String, String> opciones(String[] args) {
        Map<String, String> op = new HashMap<>();
        for (int i = 0; i < args.length; i++) {
            if (args[i].startsWith("--")) {
                String clave = args[i].substring(2);
                boolean tieneValor = i + 1 < args.length && !args[i + 1].startsWith("--");
                op.put(clave, tieneValor ? args[++i] : "true");
            }
        }
        return op;
    }
}
