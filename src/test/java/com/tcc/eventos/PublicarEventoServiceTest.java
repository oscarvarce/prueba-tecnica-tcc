package com.tcc.eventos;

import com.tcc.eventos.application.EventoPublicacionException;
import com.tcc.eventos.application.PublicarEventoService;
import com.tcc.eventos.application.port.out.EventoPublisher;
import com.tcc.eventos.application.port.out.IdempotenciaRepository;
import com.tcc.eventos.domain.EstadoGuia;
import com.tcc.eventos.domain.EventoGuia;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Test unitario del caso de uso.
 * ESTRATEGIA: Testeamos la logica de negocio sin Spring, solo con Mockito.
 */
@ExtendWith(MockitoExtension.class)
class PublicarEventoServiceTest {

    @Mock
    private IdempotenciaRepository idempotenciaRepository;

    @Mock
    private EventoPublisher eventoPublisher;

    private PublicarEventoService service;

    @BeforeEach
    void setUp() {
        service = new PublicarEventoService(idempotenciaRepository, eventoPublisher);
    }

    @Test
    void debePublicarEventoNuevo() {
        EventoGuia evento = EventoGuia.crear("GUIA-001", EstadoGuia.EN_RUTA,
                LocalDateTime.now(), "Bogota", null);

        when(idempotenciaRepository.intentarReservar(evento.getEventId())).thenReturn(true);

        boolean resultado = service.publicar(evento);

        assertThat(resultado).isTrue();
        verify(eventoPublisher).publicar(evento);
        verify(idempotenciaRepository).confirmarProcesado(evento.getEventId());
        verify(idempotenciaRepository, never()).liberarReserva(any());
    }

    @Test
    void debeIgnorarEventoDuplicado() {
        EventoGuia evento = EventoGuia.crear("GUIA-002", EstadoGuia.ENTREGADO,
                LocalDateTime.now(), "Medellin", null);

        when(idempotenciaRepository.intentarReservar(evento.getEventId())).thenReturn(false);

        boolean resultado = service.publicar(evento);

        assertThat(resultado).isFalse();
        verify(eventoPublisher, never()).publicar(any());
        verify(idempotenciaRepository, never()).confirmarProcesado(any());
        verify(idempotenciaRepository, never()).liberarReserva(any());
    }

    @Test
    void debeLiberarReservaYLanzarExcepcionSiFallaPublicacion() {
        EventoGuia evento = EventoGuia.crear("GUIA-003", EstadoGuia.NOVEDAD,
                LocalDateTime.now(), "Cali", "Direccion incorrecta");

        when(idempotenciaRepository.intentarReservar(evento.getEventId())).thenReturn(true);
        doThrow(new RuntimeException("Kafka caido")).when(eventoPublisher).publicar(evento);

        assertThatThrownBy(() -> service.publicar(evento))
                .isInstanceOf(EventoPublicacionException.class)
                .hasMessageContaining("Kafka caido");

        verify(idempotenciaRepository).liberarReserva(evento.getEventId());
        verify(idempotenciaRepository, never()).confirmarProcesado(any());
    }
}
