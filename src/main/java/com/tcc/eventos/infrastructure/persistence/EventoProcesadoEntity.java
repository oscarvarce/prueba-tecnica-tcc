package com.tcc.eventos.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entidad JPA que registra eventos en proceso o procesados para idempotencia persistente.
 */
@Entity
@Table(name = "eventos_procesados")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EventoProcesadoEntity {

    public enum EstadoProcesamiento {
        EN_PROCESO,
        PROCESADO
    }

    @Id
    private UUID eventId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoProcesamiento estado;

    private LocalDateTime fechaProcesamiento;
}
