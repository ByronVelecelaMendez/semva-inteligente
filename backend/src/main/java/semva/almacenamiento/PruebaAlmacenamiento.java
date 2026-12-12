package semva.almacenamiento;

import semva.modelo.Alerta;
import semva.modelo.Lectura;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Demostracion del modulo de almacenamiento: crea el esquema, guarda lecturas,
 * un umbral y una alerta, y luego las consulta. Sirve para comprobar que la
 * conexion a PostgreSQL funciona y para tomar capturas como evidencia.
 *
 * Ejecucion (desde la carpeta backend):
 *   mvn compile exec:java -Dexec.mainClass=semva.almacenamiento.PruebaAlmacenamiento
 * o desde Visual Studio Code con el boton Run sobre este main.
 */
public class PruebaAlmacenamiento {

    public static void main(String[] args) {
        Conexion conexion = Conexion.desdeConfiguracion();
        System.out.println("Conectando a: " + conexion.getUrl());

        new BaseDatos(conexion).inicializar();
        System.out.println("Esquema listo (tablas y datos iniciales).");

        LecturaRepositorio lecturas = new LecturaRepositorio(conexion);
        UmbralRepositorio umbrales = new UmbralRepositorio(conexion);
        AlertaRepositorio alertas = new AlertaRepositorio(conexion);

        umbrales.guardar(1, new BigDecimal("10"), new BigDecimal("35"));
        System.out.println("Umbral de Temperatura: 10 a 35 guardado.");

        LocalDateTime ahora = LocalDateTime.now().withNano(0);
        Lectura normal = Lectura.nueva(1, 1, new BigDecimal("27.4"), ahora);
        Lectura alta = Lectura.nueva(1, 1, new BigDecimal("38.2"), ahora.plusSeconds(3));

        System.out.println("Lectura normal guardada: " + lecturas.guardar(normal).isPresent());
        System.out.println("Misma lectura otra vez (duplicada) guardada: " + lecturas.guardar(normal).isPresent());

        Lectura guardadaAlta = lecturas.guardar(alta).orElseThrow();
        alertas.guardar(new Alerta(null, guardadaAlta.id(), "ALTA", "Temperatura alta: 38.2 °C", alta.fechaHora()));
        System.out.println("Lectura alta guardada con su alerta.");

        LocalDateTime desde = ahora.minusMinutes(1);
        LocalDateTime hasta = ahora.plusMinutes(1);
        List<Lectura> encontradas = lecturas.consultar(desde, hasta, null, null);
        System.out.println("\nLecturas del ultimo periodo (" + encontradas.size() + "):");
        encontradas.forEach(l -> System.out.println("  nodo " + l.idNodo() + ", variable " + l.idVariable()
                + ", valor " + l.valor() + ", " + l.fechaHora()));
        System.out.println("Alertas por variable: " + alertas.contarPorVariable(desde, hasta));
    }
}
