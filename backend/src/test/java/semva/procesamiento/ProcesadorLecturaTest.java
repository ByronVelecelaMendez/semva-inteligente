package semva.procesamiento;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import semva.adquisicion.DestinoLecturas;
import semva.alertas.NotificadorAlertas;
import semva.alertas.ResultadoEvaluacion;
import semva.alertas.ServicioAlertas;
import semva.almacenamiento.AlertaRepositorio;
import semva.almacenamiento.LecturaRepositorio;
import semva.almacenamiento.UmbralRepositorio;
import semva.almacenamiento.VariableRepositorio;
import semva.modelo.Lectura;
import semva.modelo.Variable;
import semva.procesamiento.ProcesadorLecturas.EstadoProcesamiento;
import semva.procesamiento.ProcesadorLecturas.ResultadoProcesamiento;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ProcesadorLecturasTest {

    private Map<Integer, Variable> variablesEnMemoria;
    private List<Lectura> lecturasGuardadas;
    private List<Lectura> lecturasEnviadasAAlertas;
    private boolean simularDuplicado;
    private ProcesadorLecturas procesador;

    @BeforeEach
    void setUp() {
        variablesEnMemoria = new HashMap<>();
        variablesEnMemoria.put(1, new Variable(1, "Temperatura", "°C",
                new BigDecimal("-10.00"), new BigDecimal("60.00")));
        variablesEnMemoria.put(2, new Variable(2, "Humedad", "%",
                new BigDecimal("0.00"), new BigDecimal("100.00")));

        lecturasGuardadas = new ArrayList<>();
        lecturasEnviadasAAlertas = new ArrayList<>();
        simularDuplicado = false;

        VariableRepositorio variableRepoFake = new VariableRepositorio(null) {
            @Override
            public Optional<Variable> obtener(int idVariable) {
                return Optional.ofNullable(variablesEnMemoria.get(idVariable));
            }
        };

        LecturaRepositorio lecturaRepoFake = new LecturaRepositorio(null) {
            @Override
            public Optional<Lectura> guardar(Lectura lectura) {
                if (simularDuplicado) {
                    return Optional.empty();
                }
                Lectura conId = new Lectura(
                        (long) (lecturasGuardadas.size() + 1),
                        lectura.idNodo(),
                        lectura.idVariable(),
                        lectura.valor(),
                        lectura.fechaHora()
                );
                lecturasGuardadas.add(conId);
                return Optional.of(conId);
            }
        };

        ServicioAlertas alertasFake = new ServicioAlertas(
                new UmbralRepositorio(null),
                variableRepoFake,
                new AlertaRepositorio(null),
                NotificadorAlertas.consola()
        ) {
            @Override
            public ResultadoEvaluacion procesar(Lectura lectura) {
                lecturasEnviadasAAlertas.add(lectura);
                return null;
            }
        };

        procesador = new ProcesadorLecturas(variableRepoFake, lecturaRepoFake, alertasFake);
    }

    @Test
    void lecturaValidaSeGuardaYSeEnviaAAlertasConId() {
        DestinoLecturas destino = procesador;
        Lectura entrada = Lectura.nueva(1, 1, new BigDecimal("25.50"),
                LocalDateTime.of(2026, 12, 16, 10, 0));

        destino.recibir(entrada);

        assertEquals(1, lecturasGuardadas.size());
        assertEquals(1L, lecturasGuardadas.get(0).id());
        assertEquals(1, lecturasEnviadasAAlertas.size());
        assertEquals(1L, lecturasEnviadasAAlertas.get(0).id());
    }

    @Test
    void aceptaValoresEnLosLimitesExactosDelRango() {
        LocalDateTime fecha = LocalDateTime.of(2026, 12, 16, 10, 5);

        ResultadoProcesamiento rMin = procesador.procesar(
                Lectura.nueva(1, 1, new BigDecimal("-10.00"), fecha));
        ResultadoProcesamiento rMax = procesador.procesar(
                Lectura.nueva(1, 1, new BigDecimal("60.00"), fecha.plusSeconds(1)));

        assertEquals(EstadoProcesamiento.PROCESADA, rMin.estado());
        assertEquals(EstadoProcesamiento.PROCESADA, rMax.estado());
        assertEquals(2, lecturasGuardadas.size());
        assertEquals(2, lecturasEnviadasAAlertas.size());
    }

    @Test
    void rechazaLecturaCuandoVariableNoExiste() {
        Lectura entrada = Lectura.nueva(1, 99, new BigDecimal("22.00"),
                LocalDateTime.of(2026, 12, 16, 10, 10));

        ResultadoProcesamiento resultado = procesador.procesar(entrada);

        assertFalse(resultado.fueAceptada());
        assertEquals(EstadoProcesamiento.VARIABLE_INEXISTENTE, resultado.estado());
        assertTrue(lecturasGuardadas.isEmpty());
        assertTrue(lecturasEnviadasAAlertas.isEmpty());
    }

    @Test
    void rechazaLecturaFueraDeRangoInferiorYSuperior() {
        LocalDateTime fecha = LocalDateTime.of(2026, 12, 16, 10, 15);

        ResultadoProcesamiento bajoMin = procesador.procesar(
                Lectura.nueva(1, 2, new BigDecimal("-0.01"), fecha));
        ResultadoProcesamiento sobreMax = procesador.procesar(
                Lectura.nueva(1, 2, new BigDecimal("100.01"), fecha.plusSeconds(1)));

        assertEquals(EstadoProcesamiento.FUERA_DE_RANGO, bajoMin.estado());
        assertEquals(EstadoProcesamiento.FUERA_DE_RANGO, sobreMax.estado());
        assertTrue(lecturasGuardadas.isEmpty());
        assertTrue(lecturasEnviadasAAlertas.isEmpty());
    }

    @Test
    void noLlamaAAlertasSiLaLecturaEsDuplicada() {
        simularDuplicado = true;
        Lectura entrada = Lectura.nueva(1, 1, new BigDecimal("24.00"),
                LocalDateTime.of(2026, 12, 16, 10, 20));

        ResultadoProcesamiento resultado = procesador.procesar(entrada);

        assertEquals(EstadoProcesamiento.DUPLICADA, resultado.estado());
        assertTrue(lecturasGuardadas.isEmpty());
        assertTrue(lecturasEnviadasAAlertas.isEmpty());
    }

    @Test
    void lanzaExcepcionSiLecturaEsNula() {
        assertThrows(IllegalArgumentException.class, () -> procesador.recibir(null));
    }
}