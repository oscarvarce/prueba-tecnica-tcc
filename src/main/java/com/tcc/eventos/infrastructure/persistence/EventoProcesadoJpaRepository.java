package com.tcc.eventos.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface EventoProcesadoJpaRepository extends JpaRepository<EventoProcesadoEntity, UUID> {
}
