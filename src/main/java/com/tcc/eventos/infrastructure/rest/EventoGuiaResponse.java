package com.tcc.eventos.infrastructure.rest;

import lombok.Builder;
import lombok.Data;

import java.util.UUID;

/**
 * DTO de salida: responde con el eventId generado y el estado del procesamiento.
 */
@Data
@Builder
public class EventoGuiaResponse {
    private UUID eventId;
    private String numeroGuia;
    private boolean publicado;
    private String mensaje;
}