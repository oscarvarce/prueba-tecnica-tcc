package com.tcc.eventos.infrastructure.persistence;

import com.tcc.eventos.application.port.out.IdempotenciaRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.Set;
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
@Profile("!prod")
public class InMemoryIdempotenciaRepository implements IdempotenciaRepository {

    private final Set<UUID> eventosProcesados = ConcurrentHashMap.newKeySet();

    @Override
    public boolean existe(UUID eventId) {
        return eventosProcesados.contains(eventId);
    }

    @Override
    public boolean marcarProcesado(UUID eventId) {
        return eventosProcesados.add(eventId);
    }
}
