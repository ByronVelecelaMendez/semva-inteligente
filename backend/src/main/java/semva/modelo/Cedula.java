package semva.modelo;

/** Validación de la cédula ecuatoriana: 10 dígitos, provincia, tercer dígito y dígito verificador (módulo 10). */
public final class Cedula {

    private Cedula() { }

    public static boolean esValida(String cedula) {
        if (cedula == null || cedula.length() != 10) {
            return false;
        }
        for (int i = 0; i < 10; i++) {
            if (cedula.charAt(i) < '0' || cedula.charAt(i) > '9') {
                return false;
            }
        }
        int provincia = Integer.parseInt(cedula.substring(0, 2));
        if ((provincia < 1 || provincia > 24) && provincia != 30) {
            return false;
        }
        if (cedula.charAt(2) > '5') {
            return false;
        }
        int suma = 0;
        for (int i = 0; i < 9; i++) {
            int d = (cedula.charAt(i) - '0') * (i % 2 == 0 ? 2 : 1);
            suma += d > 9 ? d - 9 : d;
        }
        return (10 - suma % 10) % 10 == cedula.charAt(9) - '0';
    }
}
