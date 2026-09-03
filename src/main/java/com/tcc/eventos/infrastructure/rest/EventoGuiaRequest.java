package com.tcc.eventos.infrastructure.rest;

import com.tcc.eventos.domain.EstadoGuia;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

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
public class EventoGuiaRequest {

    @NotBlank(message = "El número de guía es obligatorio")
    private String numeroGuia;

    @NotNull(message = "El estado es obligatorio")
    private EstadoGuia estado;

    @NotNull(message = "La fecha del evento es obligatoria")
    private LocalDateTime fechaEvento;

    private String ubicacion;

    private String novedad;
}