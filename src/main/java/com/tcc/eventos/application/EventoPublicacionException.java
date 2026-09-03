package com.tcc.eventos.application;

/**
 * Excepción de dominio para errores en la publicación de eventos.
 * Permite distinguir entre errores de negocio y errores técnicos.
 */
public class EventoPublicacionException extends RuntimeException {
    public EventoPublicacionException(String message, Throwable cause) {
        super(message, cause);
    }
}
