package com.tcc.eventos.infrastructure.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entidad JPA que registra eventos procesados para idempotencia persistente.
 */
@Entity
@Table(name = "eventos_procesados")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EventoProcesadoEntity {

    @Id
    private UUID eventId;

    private LocalDateTime fechaProcesamiento = LocalDateTime.now();
}
