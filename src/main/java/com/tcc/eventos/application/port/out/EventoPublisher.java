package com.tcc.eventos.application.port.out;

import com.tcc.eventos.domain.EventoGuia;

/**
 * Puerto de salida (Outbound Port): define cómo el dominio publica eventos
 * sin saber SI usamos Kafka, RabbitMQ, SNS, o un mock en memoria.
 * 
 * Esto permite cambiar el broker sin tocar la lógica de negocio.
 */
public interface EventoPublisher {

    /**
     * Publica el evento al broker de mensajería.
     * 
     * @param evento El evento a publicar
     * @throws EventoPublicacionException si falla la publicación
     */
    void publicar(EventoGuia evento);
}
