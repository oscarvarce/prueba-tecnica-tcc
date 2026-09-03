package com.tcc.eventos.infrastructure.messaging;

import com.tcc.eventos.application.port.out.EventoPublisher;
import com.tcc.eventos.domain.EventoGuia;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.context.annotation.Primary;

/**
 * Implementación mock del publisher para desarrollo local sin Kafka.
 * 
 * DECISIÓN: Permite ejecutar y probar la aplicación sin infraestructura
 * externa. En CI/CD se usa Kafka embebido (@EmbeddedKafka).
 */
@Slf4j
@Component
@Primary
@Profile("dev | test")
public class MockEventoPublisher implements EventoPublisher {

    @Override
    public void publicar(EventoGuia evento) {
        log.info("[MOCK] Evento publicado: guía={}, estado={}, eventId={}",
                evento.getNumeroGuia(), evento.getEstado(), evento.getEventId());
    }
}
