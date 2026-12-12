package semva.almacenamiento;

import java.nio.file.Path;
import java.time.LocalDateTime;

/**
 * Herramienta de linea de comandos: exporta todo el historico a un CSV.
 * Uso: ExportarHistorico [archivo.csv]   (por defecto historico_semva.csv)
 */
public class ExportarHistorico {

    public static void main(String[] args) {
        Path destino = Path.of(args.length >= 1 ? args[0] : "historico_semva.csv");
        ExportadorCsv exportador = new ExportadorCsv(Conexion.desdeConfiguracion());
        int total = exportador.exportar(LocalDateTime.of(2000, 1, 1, 0, 0),
                LocalDateTime.now().plusDays(1), null, null, destino);
        System.out.println("Lecturas exportadas: " + total);
        System.out.println("Archivo: " + destino.toAbsolutePath());
    }
}
