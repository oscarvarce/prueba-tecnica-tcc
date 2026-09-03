package com.tcc.eventos.application;

import com.tcc.eventos.application.port.in.PublicarEventoUseCase;
import com.tcc.eventos.application.port.out.EventoPublisher;
import com.tcc.eventos.application.port.out.IdempotenciaRepository;
import com.tcc.eventos.domain.EventoGuia;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Servicio de aplicación: orquesta la publicación de eventos con idempotencia.
 * 
 * FLUJO CORREGIDO:
 * 1. Verifica si el evento ya fue procesado (solo lectura)
 * 2. Si es nuevo: publica al broker
 * 3. Si la publicación es exitosa: marca como procesado
 * 4. Si falla: NO marca como procesado (permite reintentos)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PublicarEventoService implements PublicarEventoUseCase {

    private final IdempotenciaRepository idempotenciaRepository;
    private final EventoPublisher eventoPublisher;

    @Override
    public boolean publicar(EventoGuia evento) {
        log.info("Recibido evento para guía {} con estado {}", 
             evento.getNumeroGuia(), evento.getEstado());

        // PASO 1: Verificar si ya existe (SOLO LECTURA)
        if (idempotenciaRepository.existe(evento.getEventId())) {
            log.warn("Evento duplicado detectado: eventId={}. Ignorando.", evento.getEventId());
            return false;
    }

        // PASO 2: Publicar al broker
        try {
            eventoPublisher.publicar(evento);
        
            // PASO 3: SOLO después de publicar exitosamente, marcar como procesado
            idempotenciaRepository.marcarProcesado(evento.getEventId());
            log.info("Evento publicado exitosamente: eventId={}", evento.getEventId());
            return true;
        
        } catch (Exception e) {
            log.error("Error publicando evento {}: {}", evento.getEventId(), e.getMessage(), e);
            throw new EventoPublicacionException("Fallo al publicar evento: " + e.getMessage(), e);
        }
    }
}