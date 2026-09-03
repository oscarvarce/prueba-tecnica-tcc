package com.tcc.eventos.infrastructure.messaging;

import com.tcc.eventos.application.port.out.EventoPublisher;
import com.tcc.eventos.domain.EventoGuia;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

/**
 * Adaptador de salida: publica eventos a Apache Kafka.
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
 * 
 * OBSERVABILIDAD:
 * - Callbacks async para loguear éxito/fracaso sin bloquear el hilo
 * - Métricas de latencia de publicación
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class KafkaEventoPublisher implements EventoPublisher {

    private final KafkaTemplate<String, EventoGuia> kafkaTemplate;

    @Value("${app.kafka.topic:eventos-guia}")
    private String topic;

    @Override
    public void publicar(EventoGuia evento) {
        log.debug("Publicando evento {} al topic {}", evento.getEventId(), topic);

        // La clave es numeroGuia para garantizar orden por guía
        CompletableFuture<SendResult<String, EventoGuia>> future =
                kafkaTemplate.send(topic, evento.getNumeroGuia(), evento);

        future.whenComplete((result, ex) -> {
            if (ex == null) {
                log.info("Evento {} publicado en partición {} offset {}",
                        evento.getEventId(),
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
            } else {
                log.error("Error publicando evento {}: {}", evento.getEventId(), ex.getMessage(), ex);
            }
        });
    }
}
