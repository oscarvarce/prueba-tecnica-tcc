package com.tcc.eventos.application.port.out;

import java.util.UUID;

/**
 * Puerto de salida: abstrae el mecanismo de deduplicación/idempotencia.
 * 
 * En producción puede implementarse con:
 * - Redis (rápido, TTL automático)
 * - PostgreSQL (persistente, índice único)
 * - H2 (para desarrollo y pruebas)
 * 
 * DECISIÓN: Usamos UUID como clave porque es único globalmente,
            collision-resistant y no requiere coordinación entre nodos.
 */
public interface IdempotenciaRepository {

    /**
     * Intenta reservar de forma atómica un evento como EN_PROCESO antes de publicarlo.
     *
     * @param eventId Identificador único del evento
     * @return true si se reservó por primera vez, false si ya estaba en proceso o procesado
     */
    boolean intentarReservar(UUID eventId);

    /**
     * Marca el evento como PROCESADO de forma definitiva tras la confirmación del broker.
     *
     * @param eventId Identificador único del evento
     */
    void confirmarProcesado(UUID eventId);

    /**
     * Libera la reserva EN_PROCESO si falló la publicación en el broker,
     * permitiendo que el cliente reintente con el mismo eventId.
     * Nunca debe eliminar un evento ya confirmado como PROCESADO.
     *
     * @param eventId Identificador único del evento
     */
    void liberarReserva(UUID eventId);
}
