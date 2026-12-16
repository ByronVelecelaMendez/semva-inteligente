package semva.almacenamiento;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

/**
 * Guarda contraseñas de forma segura: PBKDF2 con HMAC-SHA256, una sal aleatoria por usuario y muchas
 * repeticiones. El texto guardado tiene el formato  pbkdf2$repeticiones$sal$hash  (sal y hash en Base64).
 */
public final class Contrasenas {

    private static final int REPETICIONES = 120_000;
    private static final int BYTES_SAL = 16;
    private static final int BITS_HASH = 256;
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private Contrasenas() { }

    /** Devuelve el texto que se guarda en la base de datos para esa contraseña. */
    public static String cifrar(char[] clave) {
        byte[] sal = new byte[BYTES_SAL];
        ALEATORIO.nextBytes(sal);
        byte[] hash = calcular(clave, sal, REPETICIONES);
        return "pbkdf2$" + REPETICIONES + "$" + Base64.getEncoder().encodeToString(sal) + "$"
                + Base64.getEncoder().encodeToString(hash);
    }

    /** True si la contraseña corresponde al texto guardado. Compara en tiempo constante. */
    public static boolean verificar(char[] clave, String guardado) {
        if (clave == null || guardado == null) {
            return false;
        }
        String[] partes = guardado.split("\\$");
        if (partes.length != 4 || !"pbkdf2".equals(partes[0])) {
            return false;
        }
        try {
            int repeticiones = Integer.parseInt(partes[1]);
            byte[] sal = Base64.getDecoder().decode(partes[2]);
            byte[] esperado = Base64.getDecoder().decode(partes[3]);
            byte[] obtenido = calcular(clave, sal, repeticiones);
            return MessageDigest.isEqual(esperado, obtenido);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static byte[] calcular(char[] clave, byte[] sal, int repeticiones) {
        PBEKeySpec spec = new PBEKeySpec(clave, sal, repeticiones, BITS_HASH);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Este equipo no puede cifrar contraseñas: " + e.getMessage(), e);
        } finally {
            spec.clearPassword();
        }
    }

    /** Borra la contraseña de la memoria cuando ya no se necesita. */
    public static void borrar(char[] clave) {
        if (clave != null) {
            Arrays.fill(clave, '\0');
        }
    }
}
