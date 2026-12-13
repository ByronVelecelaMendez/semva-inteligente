package semva.alertas;

import semva.almacenamiento.BaseDatos;
import semva.almacenamiento.Conexion;
import semva.almacenamiento.LecturaRepositorio;
import semva.almacenamiento.UmbralRepositorio;
import semva.modelo.Lectura;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Demostracion del modulo de alertas con datos simulados: configura umbrales,
 * guarda lecturas dentro, debajo y encima del umbral y una de una variable sin
 * umbral, y muestra las alertas y el conteo por variable (RD-03).
 *
 * Ejecucion (desde la carpeta backend, con db.properties configurado):
 *   mvn compile exec:java -Dexec.mainClass=semva.alertas.PruebaAlertas
 * o desde Visual Studio Code con el boton Run sobre este main.
 */
public class PruebaAlertas {

    public static void main(String[] args) {
        Conexion conexion = Conexion.desdeConfiguracion();
        System.out.println("Conectando a: " + conexion.getUrl());
        new BaseDatos(conexion).inicializar();

        LecturaRepositorio lecturas = new LecturaRepositorio(conexion);
        UmbralRepositorio umbrales = new UmbralRepositorio(conexion);
        ServicioAlertas servicio = ServicioAlertas.conBaseDeDatos(conexion);

        umbrales.guardar(1, new BigDecimal("10"), new BigDecimal("35"));   // Temperatura
        umbrales.guardar(2, new BigDecimal("40"), new BigDecimal("80"));   // Humedad
        System.out.println("Umbrales: Temperatura 10 a 35, Humedad 40 a 80 (Luminosidad sin umbral).\n");

        LocalDateTime ahora = LocalDateTime.now().withNano(0);
        Lectura[] simuladas = {
                Lectura.nueva(1, 1, new BigDecimal("27.4"), ahora),
                Lectura.nueva(1, 1, new BigDecimal("38.2"), ahora.plusSeconds(1)),
                Lectura.nueva(2, 1, new BigDecimal("4.5"), ahora.plusSeconds(2)),
                Lectura.nueva(1, 2, new BigDecimal("35"), ahora.plusSeconds(3)),
                Lectura.nueva(1, 3, new BigDecimal("850"), ahora.plusSeconds(4)),
        };
        for (Lectura l : simuladas) {
            lecturas.guardar(l).ifPresent(guardada -> {
                servicio.procesar(guardada);
                System.out.printf("   tiempo de respuesta: %.2f ms%n", servicio.ultimoTiempoRespuestaMs());
            });
        }
        System.out.println("\nAlertas por variable (RD-03): "
                + servicio.contarPorVariable(ahora.minusMinutes(1), ahora.plusMinutes(1)));
    }
}
