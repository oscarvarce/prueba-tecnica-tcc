package com.tcc.eventos.infrastructure.rest;

import com.tcc.eventos.application.port.in.PublicarEventoUseCase;
import com.tcc.eventos.domain.EventoGuia;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Controlador REST: adaptador primario que expone el caso de uso al mundo exterior.
 * 
 * ENDPOINT: POST /api/v1/eventos-guia
 * 
 * OBSERVABILIDAD: Contadores de métricas para eventos recibidos, publicados y duplicados.
 * En producción estas métricas se exportan a Prometheus y se visualizan en Grafana.
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/eventos-guia")
@RequiredArgsConstructor
public class EventoGuiaController {

    private final PublicarEventoUseCase publicarEventoUseCase;
    private final MeterRegistry meterRegistry;

    @PostMapping
    public ResponseEntity<EventoGuiaResponse> recibirEvento(@Valid @RequestBody EventoGuiaRequest request) {

        // Métrica: contar eventos recibidos
        Counter.builder("eventos_guia_recibidos")
                .tag("estado", request.getEstado().name())
                .register(meterRegistry)
                .increment();

        log.info("POST /api/v1/eventos-guia - Guía: {}, Estado: {}", 
                 request.getNumeroGuia(), request.getEstado());

        // Mapeo DTO -> Dominio preservando el eventId enviado por el cliente
        EventoGuia evento = EventoGuia.crearConId(
                request.getEventId(),
                request.getNumeroGuia(),
                request.getEstado(),
                request.getFechaEvento(),
                request.getUbicacion(),
                request.getNovedad()
        );

        boolean publicado = publicarEventoUseCase.publicar(evento);

        if (publicado) {
            Counter.builder("eventos_guia_publicados")
                    .tag("estado", request.getEstado().name())
                    .register(meterRegistry)
                    .increment();

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(EventoGuiaResponse.builder()
                            .eventId(evento.getEventId())
                            .numeroGuia(evento.getNumeroGuia())
                            .publicado(true)
                            .mensaje("Evento publicado exitosamente")
                            .build());
        } else {
            Counter.builder("eventos_guia_duplicados")
                    .tag("estado", request.getEstado().name())
                    .register(meterRegistry)
                    .increment();

            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(EventoGuiaResponse.builder()
                            .eventId(evento.getEventId())
                            .numeroGuia(evento.getNumeroGuia())
                            .publicado(false)
                            .mensaje("Evento duplicado ignorado (idempotencia)")
                            .build());
        }
    }
}
