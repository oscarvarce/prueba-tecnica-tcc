package com.tcc.eventos.application.port.in;

import com.tcc.eventos.domain.EventoGuia;

/**
 * Puerto de entrada (Inbound Port): define el contrato que la capa de aplicación
 * expone al mundo exterior (REST, CLI, mensajería, etc.).
 * 
 * ARQUITECTURA HEXAGONAL: El dominio no conoce quién lo llama.
 * Solo define QUÉ operaciones están disponibles.
 */
public interface PublicarEventoUseCase {

    /**
     * Publica un evento de guía al flujo de eventos.
     * 
     * @param evento El evento a publicar
     * @return true si fue publicado exitosamente, false si ya existía (idempotencia)
     * @throws IllegalArgumentException si el evento es inválido
     */
    boolean publicar(EventoGuia evento);
}
