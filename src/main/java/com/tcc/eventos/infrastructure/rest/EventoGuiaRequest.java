package com.tcc.eventos.infrastructure.rest;

import com.tcc.eventos.domain.EstadoGuia;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DTO de entrada para recibir eventos de guía vía REST.
 * 
 * DECISIÓN: Separar DTO de entidad de dominio permite:
 * - Validación declarativa con Jakarta Validation
 * - Evitar exponer la estructura interna del dominio
 * - Transformaciones controladas (fecha de string a LocalDateTime, etc.)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EventoGuiaRequest {

    @NotNull(message = "El eventId es obligatorio para garantizar idempotencia")
    private UUID eventId;

    @NotBlank(message = "El número de guía es obligatorio")
    private String numeroGuia;

    @NotNull(message = "El estado es obligatorio")
    private EstadoGuia estado;

    @NotNull(message = "La fecha del evento es obligatoria")
    private LocalDateTime fechaEvento;

    private String ubicacion;

    private String novedad;
}
