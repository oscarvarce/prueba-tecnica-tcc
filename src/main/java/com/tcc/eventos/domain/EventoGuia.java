package com.tcc.eventos.domain;

import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

/**
 * Entidad de dominio: representa un evento de cambio de estado de una guía logística.
 * 
 * DECISIÓN: Es inmutable. Una vez creado, no cambia. Esto garantiza consistencia
 * en sistemas distribuidos y facilita el razonamiento sobre concurrencia.
 * 
 * El eventId (UUID) es el identificador único del evento, NO de la guía.
 * Sirve para idempotencia: si llega el mismo eventId dos veces, solo se procesa una.
 */
@Getter
@Builder
@EqualsAndHashCode(of = "eventId")
@ToString
public class EventoGuia {

    private final UUID eventId;
    private final String numeroGuia;
    private final EstadoGuia estado;
    private final LocalDateTime fechaEvento;
    private final String ubicacion;
    private final String novedad;

    /**
     * Factory method que genera automáticamente el eventId.
     * Útil para pruebas o casos donde aún no existe un identificador externo.
     */
    public static EventoGuia crear(String numeroGuia, EstadoGuia estado,
                                    LocalDateTime fechaEvento, String ubicacion, String novedad) {
        return crearConId(UUID.randomUUID(), numeroGuia, estado, fechaEvento, ubicacion, novedad);
    }

    /**
     * Factory method que preserva el eventId provisto por el emisor para idempotencia.
     */
    public static EventoGuia crearConId(UUID eventId, String numeroGuia, EstadoGuia estado,
                                        LocalDateTime fechaEvento, String ubicacion, String novedad) {
        return EventoGuia.builder()
                .eventId(Objects.requireNonNull(eventId, "El eventId no puede ser nulo"))
                .numeroGuia(numeroGuia)
                .estado(estado)
                .fechaEvento(fechaEvento)
                .ubicacion(ubicacion)
                .novedad(novedad)
                .build();
    }
}
