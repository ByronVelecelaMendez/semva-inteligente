package semva.modelo;

import java.time.LocalDateTime;

/** Alerta generada por una lectura fuera de su umbral (tabla ALERTA). Tipo: BAJA o ALTA. */
public record Alerta(Long id, long idLectura, String tipo, String mensaje, LocalDateTime fechaHora) { }
