package com.tcc.eventos.infrastructure.messaging;

import com.tcc.eventos.application.EventoPublicacionException;
import com.tcc.eventos.application.port.out.EventoPublisher;
import com.tcc.eventos.domain.EventoGuia;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Adaptador de salida: publica eventos a Apache Kafka esperando confirmación (ACK).
 * 
 * CONFIGURACIÓN CLAVE EN PRODUCCIÓN:
 * - acks=all: espera confirmación de TODAS las réplicas (durabilidad máxima)
 * - retries=3: reintentos automáticos ante fallos transitorios
 * - enable.idempotence=true: previene duplicados en reintentos (Kafka >= 0.11)
 * - linger.ms=5: agrupa mensajes pequeños para mejor throughput
 * 
 * PARTICIONAMIENTO:
 * - La clave es el numeroGuia, lo que garantiza que TODOS los eventos
 *   de una misma guía van a la MISMA partición, preservando el ORDEN.
 */
@Slf4j
@Component
@Profile("!dev & !test")
@RequiredArgsConstructor
public class KafkaEventoPublisher implements EventoPublisher {

    private final KafkaTemplate<String, EventoGuia> kafkaTemplate;

    @Value("${app.kafka.topic:eventos-guia}")
    private String topic;

    @Value("${app.kafka.send-timeout-seconds:5}")
    private long sendTimeoutSeconds;

    @Override
    public void publicar(EventoGuia evento) {
        log.debug("Publicando evento {} al topic {}", evento.getEventId(), topic);

        try {
            // Espera confirmación del broker antes de retornar para evitar falsos positivos
            SendResult<String, EventoGuia> result = kafkaTemplate
                    .send(topic, evento.getNumeroGuia(), evento)
                    .get(sendTimeoutSeconds, TimeUnit.SECONDS);

            log.info("Evento {} publicado en partición {} offset {}",
                    evento.getEventId(),
                    result.getRecordMetadata().partition(),
                    result.getRecordMetadata().offset());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new EventoPublicacionException(
                    "Publicación interrumpida para evento " + evento.getEventId(), e);
        } catch (ExecutionException | TimeoutException e) {
            throw new EventoPublicacionException(
                    "Error confirmando publicación en Kafka para evento " + evento.getEventId() + ": " + e.getMessage(), e);
        }
    }
}
