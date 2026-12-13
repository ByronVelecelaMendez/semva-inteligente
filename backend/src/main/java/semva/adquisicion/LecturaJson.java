package semva.adquisicion;

import semva.modelo.Lectura;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Convierte el mensaje JSON que envia el ESP32 a lecturas en el formato comun.
 *
 * Acepta un objeto o un arreglo de objetos con los campos de la tabla LECTURA:
 * <pre>
 * [ {"id_nodo": 1, "id_variable": 1, "valor": 27.4, "fecha_hora": "2026-12-14 08:00:00"},
 *   {"id_nodo": 1, "id_variable": 2, "valor": 65.0, "fecha_hora": "2026-12-14 08:00:00"} ]
 * </pre>
 * fecha_hora es opcional: si el nodo no la envia (por ejemplo, porque todavia no
 * sincronizo su reloj por NTP) se usa la hora del servidor al recibirla.
 *
 * Aqui solo se revisa la forma del mensaje (que sea JSON y que los campos tengan
 * el tipo correcto). La validacion de rango y duplicados es de procesamiento (ALG-01).
 * Se programa a mano para no agregar dependencias al proyecto.
 */
public final class LecturaJson {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final String texto;
    private int pos;

    private LecturaJson(String texto) {
        this.texto = texto;
    }

    public static List<Lectura> leer(String json, Supplier<LocalDateTime> reloj) {
        if (json == null || json.isBlank()) {
            throw new FormatoLecturaException("El mensaje esta vacio");
        }
        LecturaJson p = new LecturaJson(json);
        List<Map<String, Object>> objetos = new ArrayList<>();
        p.espacios();
        if (p.ver() == '[') {
            p.pos++;
            p.espacios();
            if (p.ver() == ']') {
                p.pos++;
            } else {
                while (true) {
                    objetos.add(p.objeto());
                    p.espacios();
                    char c = p.siguiente();
                    if (c == ']') break;
                    if (c != ',') throw p.error("se esperaba ',' o ']'");
                }
            }
        } else {
            objetos.add(p.objeto());
        }
        p.espacios();
        if (p.pos < p.texto.length()) {
            throw p.error("hay texto despues del JSON");
        }
        if (objetos.isEmpty()) {
            throw new FormatoLecturaException("El mensaje no trae lecturas");
        }
        List<Lectura> lecturas = new ArrayList<>(objetos.size());
        for (int i = 0; i < objetos.size(); i++) {
            lecturas.add(aLectura(objetos.get(i), i + 1, reloj));
        }
        return lecturas;
    }

    /** Convierte una lectura al mismo JSON que envia el ESP32 (util para pruebas). */
    public static String escribir(Lectura l) {
        return "{\"id_nodo\":" + l.idNodo() + ",\"id_variable\":" + l.idVariable()
                + ",\"valor\":" + l.valor().toPlainString()
                + ",\"fecha_hora\":\"" + l.fechaHora().format(FORMATO_FECHA) + "\"}";
    }

    public static String escribir(List<Lectura> lecturas) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < lecturas.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(escribir(lecturas.get(i)));
        }
        return sb.append(']').toString();
    }

    // ---------- Conversion a Lectura ----------

    private static Lectura aLectura(Map<String, Object> o, int numero, Supplier<LocalDateTime> reloj) {
        String donde = "lectura #" + numero + ": ";
        int idNodo = entero(o, "id_nodo", donde);
        int idVariable = entero(o, "id_variable", donde);
        Object valor = o.get("valor");
        if (!(valor instanceof BigDecimal)) {
            throw new FormatoLecturaException(donde + "falta 'valor' o no es un numero");
        }
        Object fecha = o.get("fecha_hora");
        LocalDateTime fechaHora;
        if (fecha == null) {
            fechaHora = reloj.get();
        } else if (fecha instanceof String s) {
            fechaHora = fecha(s, donde);
        } else {
            throw new FormatoLecturaException(donde + "'fecha_hora' debe ser texto");
        }
        return Lectura.nueva(idNodo, idVariable, (BigDecimal) valor, fechaHora.truncatedTo(ChronoUnit.SECONDS));
    }

    private static int entero(Map<String, Object> o, String campo, String donde) {
        Object v = o.get(campo);
        if (!(v instanceof BigDecimal n)) {
            throw new FormatoLecturaException(donde + "falta '" + campo + "' o no es un numero");
        }
        try {
            return n.intValueExact();
        } catch (ArithmeticException e) {
            throw new FormatoLecturaException(donde + "'" + campo + "' debe ser un entero");
        }
    }

    private static LocalDateTime fecha(String s, String donde) {
        try {
            return LocalDateTime.parse(s.trim().replace('T', ' '), FORMATO_FECHA);
        } catch (DateTimeParseException e) {
            throw new FormatoLecturaException(donde + "'fecha_hora' debe tener el formato yyyy-MM-dd HH:mm:ss");
        }
    }

    // ---------- Lector de JSON (solo lo necesario: objetos planos) ----------

    private Map<String, Object> objeto() {
        espacios();
        if (siguiente() != '{') throw error("se esperaba '{'");
        Map<String, Object> mapa = new HashMap<>();
        espacios();
        if (ver() == '}') {
            pos++;
            return mapa;
        }
        while (true) {
            espacios();
            String clave = cadena();
            espacios();
            if (siguiente() != ':') throw error("se esperaba ':'");
            espacios();
            mapa.put(clave, valor());
            espacios();
            char c = siguiente();
            if (c == '}') return mapa;
            if (c != ',') throw error("se esperaba ',' o '}'");
        }
    }

    private Object valor() {
        char c = ver();
        if (c == '"') return cadena();
        if (c == '-' || Character.isDigit(c)) return numero();
        if (texto.startsWith("null", pos)) { pos += 4; return null; }
        if (texto.startsWith("true", pos)) { pos += 4; return Boolean.TRUE; }
        if (texto.startsWith("false", pos)) { pos += 5; return Boolean.FALSE; }
        throw error("valor no admitido (solo texto, numero o null)");
    }

    private String cadena() {
        if (siguiente() != '"') throw error("se esperaba texto entre comillas");
        StringBuilder sb = new StringBuilder();
        while (true) {
            char c = siguiente();
            if (c == '"') return sb.toString();
            if (c == '\\') {
                char e = siguiente();
                switch (e) {
                    case '"', '\\', '/' -> sb.append(e);
                    case 'n' -> sb.append('\n');
                    case 't' -> sb.append('\t');
                    case 'r' -> sb.append('\r');
                    case 'b' -> sb.append('\b');
                    case 'f' -> sb.append('\f');
                    case 'u' -> {
                        if (pos + 4 > texto.length()) throw error("escape \\u incompleto");
                        try {
                            sb.append((char) Integer.parseInt(texto.substring(pos, pos + 4), 16));
                        } catch (NumberFormatException ex) {
                            throw error("escape \\u no valido");
                        }
                        pos += 4;
                    }
                    default -> throw error("escape no valido");
                }
            } else {
                sb.append(c);
            }
        }
    }

    private BigDecimal numero() {
        int inicio = pos;
        while (pos < texto.length() && "+-0123456789.eE".indexOf(texto.charAt(pos)) >= 0) {
            pos++;
        }
        try {
            return new BigDecimal(texto.substring(inicio, pos));
        } catch (NumberFormatException e) {
            pos = inicio;
            throw error("numero no valido");
        }
    }

    private void espacios() {
        while (pos < texto.length() && Character.isWhitespace(texto.charAt(pos))) pos++;
    }

    private char ver() {
        return pos < texto.length() ? texto.charAt(pos) : '\0';
    }

    private char siguiente() {
        if (pos >= texto.length()) throw error("el mensaje termina antes de tiempo");
        return texto.charAt(pos++);
    }

    private FormatoLecturaException error(String detalle) {
        return new FormatoLecturaException("JSON no valido en la posicion " + pos + ": " + detalle);
    }
}
