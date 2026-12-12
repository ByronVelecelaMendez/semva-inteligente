package semva.almacenamiento;

import java.time.LocalDateTime;

/**
 * Herramienta de linea de comandos: elimina lecturas con mas de N dias de antiguedad.
 * Uso: LimpiarHistorico <dias> [confirmar]
 * Sin la palabra "confirmar" solo muestra cuantas lecturas se eliminarian.
 */
public class LimpiarHistorico {

    public static void main(String[] args) {
        if (args.length < 1) {
            System.out.println("Uso: LimpiarHistorico <dias> [confirmar]");
            return;
        }
        int dias;
        try {
            dias = Integer.parseInt(args[0]);
        } catch (NumberFormatException e) {
            System.out.println("Los dias deben ser un numero entero.");
            return;
        }
        if (dias < 1) {
            System.out.println("Los dias deben ser 1 o mas.");
            return;
        }
        LimpiezaHistorico limpieza = new LimpiezaHistorico(Conexion.desdeConfiguracion());
        LocalDateTime limite = LocalDateTime.now().minusDays(dias);
        long cantidad = limpieza.contarAnterioresA(limite);
        System.out.println("Lecturas anteriores a " + limite.withNano(0) + ": " + cantidad);
        if (args.length >= 2 && args[1].equalsIgnoreCase("confirmar")) {
            System.out.println("Eliminadas: " + limpieza.eliminarAnterioresA(limite));
        } else {
            System.out.println("No se elimino nada. Agrega la palabra confirmar para eliminar.");
        }
    }
}
