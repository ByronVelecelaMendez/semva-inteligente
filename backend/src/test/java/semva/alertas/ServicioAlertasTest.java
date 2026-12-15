package semva.alertas;

import org.junit.jupiter.api.Test;
import semva.almacenamiento.AlertaRepositorio;
import semva.almacenamiento.UmbralRepositorio;
import semva.almacenamiento.VariableRepositorio;
import semva.modelo.Alerta;
import semva.modelo.Lectura;
import semva.modelo.Umbral;
import semva.modelo.Variable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/** Pruebas del flujo de alertas con repositorios simulados en memoria (sin base de datos). */
class ServicioAlertasTest {

    static final LocalDateTime T0 = LocalDateTime.of(2026, 12, 14, 8, 0);

    final List<Alerta> guardadas = new ArrayList<>();
    final List<ResultadoEvaluacion> mostradas = new ArrayList<>();

    final UmbralRepositorio umbrales = new UmbralRepositorio(null) {
        @Override
        public Optional<Umbral> obtener(int idVariable) {
            return idVariable == 1
                    ? Optional.of(new Umbral(1, 1, new BigDecimal("10"), new BigDecimal("35")))
                    : Optional.empty();
        }
    };
    final VariableRepositorio variables = new VariableRepositorio(null) {
        @Override
        public Optional<Variable> obtener(int idVariable) {
            return Optional.of(new Variable(idVariable, idVariable == 1 ? "Temperatura" : "Luminosidad",
                    idVariable == 1 ? "°C" : "lux", BigDecimal.ZERO, new BigDecimal("100000")));
        }
    };
    final AlertaRepositorio alertas = new AlertaRepositorio(null) {
        @Override
        public Alerta guardar(Alerta a) {
            Alerta conId = new Alerta((long) guardadas.size() + 1, a.idLectura(), a.tipo(), a.mensaje(), a.fechaHora());
            guardadas.add(conId);
            return conId;
        }
    };

    final ServicioAlertas servicio = new ServicioAlertas(umbrales, variables, alertas, mostradas::add);

    @Test
    void lecturaFueraDeUmbralSeGuardaYSeMuestra() {
        ResultadoEvaluacion r = servicio.procesar(new Lectura(5L, 1, 1, new BigDecimal("38.2"), T0));
        assertEquals(1, guardadas.size());
        assertEquals("ALTA", guardadas.get(0).tipo());
        assertEquals(1L, r.alerta().orElseThrow().id(), "la alerta devuelta trae el id de la base");
        assertEquals(List.of(r), mostradas);
        assertTrue(servicio.ultimoTiempoRespuestaMs() >= 0);
    }

    @Test
    void lecturaNormalNoSeGuardaPeroSeMuestra() {
        servicio.procesar(new Lectura(6L, 1, 1, new BigDecimal("20"), T0));
        assertTrue(guardadas.isEmpty());
        assertEquals(ResultadoEvaluacion.Estado.NORMAL, mostradas.get(0).estado());
    }

    @Test
    void variableSinUmbralNoGuardaAlerta() {
        servicio.procesar(new Lectura(7L, 1, 3, new BigDecimal("850"), T0));
        assertTrue(guardadas.isEmpty());
        assertEquals(ResultadoEvaluacion.Estado.SIN_UMBRAL, mostradas.get(0).estado());
    }
}
