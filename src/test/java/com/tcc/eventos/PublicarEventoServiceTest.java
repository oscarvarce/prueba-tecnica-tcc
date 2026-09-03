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

        // ✅ El evento NO existe
        when(idempotenciaRepository.existe(evento.getEventId())).thenReturn(false);
        // ✅ Marcar como procesado (simula éxito)
        when(idempotenciaRepository.marcarProcesado(evento.getEventId())).thenReturn(true);

        boolean resultado = service.publicar(evento);

        assertThat(resultado).isTrue();
        verify(eventoPublisher).publicar(evento);
        verify(idempotenciaRepository).marcarProcesado(evento.getEventId());
    }

    @Test
    void debeIgnorarEventoDuplicado() {
        EventoGuia evento = EventoGuia.crear("GUIA-002", EstadoGuia.ENTREGADO,
                LocalDateTime.now(), "Medellin", null);

        // ✅ El evento YA existe (duplicado)
        when(idempotenciaRepository.existe(evento.getEventId())).thenReturn(true);

        boolean resultado = service.publicar(evento);

        assertThat(resultado).isFalse();
        verify(eventoPublisher, never()).publicar(any());
        verify(idempotenciaRepository, never()).marcarProcesado(any());
    }

    @Test
    void debeLanzarExcepcionSiFallaPublicacion() {
        EventoGuia evento = EventoGuia.crear("GUIA-003", EstadoGuia.NOVEDAD,
                LocalDateTime.now(), "Cali", "Direccion incorrecta");

        // ✅ El evento NO existe
        when(idempotenciaRepository.existe(evento.getEventId())).thenReturn(false);
        // ✅ Simular que la publicación falla
        doThrow(new RuntimeException("Kafka caido")).when(eventoPublisher).publicar(evento);

        assertThatThrownBy(() -> service.publicar(evento))
                .isInstanceOf(EventoPublicacionException.class)
                .hasMessageContaining("Kafka caido");

        // ✅ Verificar que NO se marcó como procesado
        verify(idempotenciaRepository, never()).marcarProcesado(any());
    }
}