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
     * Verifica si un evento ya fue procesado.
     * @param eventId ID del evento
     * @return true si ya fue procesado
     */
    boolean existe(UUID eventId);
    
    /**
     * Marca un evento como procesado.
     * @param eventId ID del evento
     * @return true si se marcó exitosamente (era nuevo)
     */
    boolean marcarProcesado(UUID eventId);
}
