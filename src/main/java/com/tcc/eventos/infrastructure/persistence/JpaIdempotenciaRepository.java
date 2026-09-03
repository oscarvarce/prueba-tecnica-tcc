package com.tcc.eventos.infrastructure.persistence;

import com.tcc.eventos.application.port.out.IdempotenciaRepository;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Implementación JPA de idempotencia usando base de datos relacional.
 * 
 * VENTAJAS:
 * - Persistente: sobrevive reinicios del servicio
 * - Índice único en eventId garantiza atomicidad a nivel de BD
 * - Compartible entre múltiples instancias del servicio (escalabilidad horizontal)
 * 
 * DESVENTAJAS:
 * - Más lento que Redis (I/O de disco)
 * - Puede ser cuello de botella en picos extremos
 * 
 * ESTRATEGIA HÍBRIDA EN PRODUCCIÓN:
 * 1. Intentar en Redis primero (rápido)
 * 2. Si Redis falla, fallback a BD (seguro)
 * 3. TTL en Redis para limpieza automática
 */
@Repository
@Primary
@Profile("jpa")
public class JpaIdempotenciaRepository implements IdempotenciaRepository {

    private final EventoProcesadoJpaRepository jpaRepository;

    public JpaIdempotenciaRepository(EventoProcesadoJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public boolean existe(UUID eventId) {
        return jpaRepository.existsById(eventId);
    }

    @Override
    @Transactional
    public boolean marcarProcesado(UUID eventId) {
        try {
            EventoProcesadoEntity entity = new EventoProcesadoEntity(eventId, java.time.LocalDateTime.now());
            jpaRepository.save(entity);
            jpaRepository.flush(); // fuerza el INSERT inmediatamente
            return true;
        } catch (DataIntegrityViolationException e) {
            // El eventId ya existe (violación de clave primaria)
            return false;
        }
    }
}