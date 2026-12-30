package com.tcc.eventos.application;

import com.tcc.eventos.application.port.in.PublicarEventoUseCase;
import com.tcc.eventos.application.port.out.EventoPublisher;
import com.tcc.eventos.application.port.out.IdempotenciaRepository;
import com.tcc.eventos.domain.EventoGuia;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Servicio de aplicación: orquesta la publicación de eventos con idempotencia.
 *
 * FLUJO (at-least-once con reserva en 2 fases):
 * 1. Reserva el eventId de forma atómica como EN_PROCESO
 * 2. Si ya existe (EN_PROCESO o PROCESADO): retorna false (sin duplicar)
 * 3. Si es nuevo: publica al broker esperando confirmación (ACK)
 * 4. Si el broker confirma: marca el eventId como PROCESADO
 * 5. Si falla la publicación: libera la reserva EN_PROCESO para permitir reintento
 *
 * NOTA: Si el proceso cae justo entre el ACK de Kafka y confirmarProcesado(),
 * un reintento puede re-publicar (at-least-once). Para atomicidad estricta en
 * producción, usar Transactional Outbox Pattern + consumidores idempotentes.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PublicarEventoService implements PublicarEventoUseCase {

    private final IdempotenciaRepository idempotenciaRepository;
    private final EventoPublisher eventoPublisher;

    @Override
    public boolean publicar(EventoGuia evento) {
        log.info("Recibido evento {} para guía {} con estado {}",
                 evento.getEventId(), evento.getNumeroGuia(), evento.getEstado());

        // PASO 1: Reservar atómicamente el evento antes de publicar
        boolean reservado = idempotenciaRepository.intentarReservar(evento.getEventId());

        if (!reservado) {
            log.warn("Evento duplicado o en proceso detectado: eventId={}. Ignorando.", evento.getEventId());
            return false;
        }

        // PASO 2: Publicar al broker esperando confirmación
        try {
            eventoPublisher.publicar(evento);
        } catch (Exception e) {
            log.error("Error publicando evento {}: {}. Liberando reserva para permitir reintento.",
                    evento.getEventId(), e.getMessage(), e);
            try {
                idempotenciaRepository.liberarReserva(evento.getEventId());
            } catch (Exception releaseEx) {
                log.error("Error liberando reserva para eventId={}: {}",
                        evento.getEventId(), releaseEx.getMessage(), releaseEx);
            }
            throw new EventoPublicacionException("Fallo al publicar evento: " + e.getMessage(), e);
        }

        // PASO 3: Confirmar idempotencia solo después de que el broker confirmó
        idempotenciaRepository.confirmarProcesado(evento.getEventId());
        log.info("Evento publicado y confirmado exitosamente: eventId={}", evento.getEventId());
        return true;
    }
}
