package com.tcc.eventos.infrastructure.persistence;

import com.tcc.eventos.application.port.out.IdempotenciaRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Implementación en memoria de idempotencia usando ConcurrentHashMap.
 * 
 * USO: Desarrollo local, pruebas unitarias, demos.
 * 
 * DECISIÓN: ConcurrentHashMap garantiza thread-safety sin bloqueos globales.
 * En producción se reemplaza por RedisIdempotenciaRepository o JpaIdempotenciaRepository.
 */
@Repository
@Profile("!prod & !jpa")
public class InMemoryIdempotenciaRepository implements IdempotenciaRepository {

    private enum Estado {
        EN_PROCESO,
        PROCESADO
    }

    private final ConcurrentHashMap<UUID, Estado> eventos = new ConcurrentHashMap<>();

    @Override
    public boolean intentarReservar(UUID eventId) {
        return eventos.putIfAbsent(eventId, Estado.EN_PROCESO) == null;
    }

    @Override
    public void confirmarProcesado(UUID eventId) {
        eventos.computeIfPresent(eventId, (id, estado) -> Estado.PROCESADO);
    }

    @Override
    public void liberarReserva(UUID eventId) {
        eventos.remove(eventId, Estado.EN_PROCESO);
    }
}
