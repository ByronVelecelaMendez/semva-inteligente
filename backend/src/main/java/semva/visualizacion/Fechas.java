package semva.visualizacion;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/** Lectura y escritura de fechas como las escribe el usuario: 2026-12-14 08:00 */
public final class Fechas {

    public static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    public static final DateTimeFormatter FORMATO_SEGUNDOS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private Fechas() { }

    /** Texto para mostrar en un campo: 2026-12-14 08:00 */
    public static String texto(LocalDateTime fecha) {
        return fecha.format(FORMATO);
    }

    /** Texto con segundos: 2026-12-14 08:00:30 */
    public static String textoConSegundos(LocalDateTime fecha) {
        return fecha.format(FORMATO_SEGUNDOS);
    }

    /**
     * Lee una fecha-hora escrita como "2026-12-14 08:00", "2026-12-14 08:00:30" o solo "2026-12-14".
     * Con esFin = true, sin segundos incluye todo ese minuto y solo con el dia incluye todo el dia,
     * para que el periodo "hasta" no deje lecturas afuera.
     *
     * @throws IllegalArgumentException si el texto esta vacio o no es una fecha valida
     */
    public static LocalDateTime leer(String texto, boolean esFin, String nombreCampo) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException("Escriba la fecha '" + nombreCampo + "' (ejemplo: 2026-12-14 08:00)");
        }
        String t = texto.trim().replace('T', ' ');
        try {
            if (t.length() == 10) {
                LocalDate dia = LocalDate.parse(t);
                return esFin ? dia.atTime(23, 59, 59) : dia.atStartOfDay();
            }
            if (t.length() == 16) {
                LocalDateTime valor = LocalDateTime.parse(t, FORMATO);
                return esFin ? valor.withSecond(59) : valor;
            }
            return LocalDateTime.parse(t, FORMATO_SEGUNDOS);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("La fecha '" + nombreCampo + "' no es valida: \"" + texto
                    + "\". Use el formato 2026-12-14 08:00");
        }
    }
}
