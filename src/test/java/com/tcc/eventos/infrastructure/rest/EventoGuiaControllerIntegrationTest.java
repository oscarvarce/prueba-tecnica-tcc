package com.tcc.eventos.infrastructure.rest;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tcc.eventos.domain.EstadoGuia;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Test de integracion del endpoint REST.
 * Perfil 'dev' usa MockEventoPublisher (no necesita Kafka).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class EventoGuiaControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void debeCrearEventoExitosamente() throws Exception {
        UUID eventId = UUID.randomUUID();
        EventoGuiaRequest request = EventoGuiaRequest.builder()
                .eventId(eventId)
                .numeroGuia("GUIA-TEST-001")
                .estado(EstadoGuia.EN_RUTA)
                .fechaEvento(LocalDateTime.now())
                .ubicacion("Bogota")
                .build();

        mockMvc.perform(post("/api/v1/eventos-guia")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.eventId").value(eventId.toString()))
                .andExpect(jsonPath("$.publicado").value(true))
                .andExpect(jsonPath("$.numeroGuia").value("GUIA-TEST-001"));
    }

    @Test
    void debeDetectarEventoDuplicadoPorEventId() throws Exception {
        UUID eventId = UUID.randomUUID();
        EventoGuiaRequest request = EventoGuiaRequest.builder()
                .eventId(eventId)
                .numeroGuia("GUIA-DUP-001")
                .estado(EstadoGuia.EN_RUTA)
                .fechaEvento(LocalDateTime.now())
                .ubicacion("Bogota")
                .build();

        String payload = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/v1/eventos-guia")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.publicado").value(true));

        mockMvc.perform(post("/api/v1/eventos-guia")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.eventId").value(eventId.toString()))
                .andExpect(jsonPath("$.publicado").value(false));
    }

    @Test
    void debeRetornar400SiFaltanCamposObligatorios() throws Exception {
        EventoGuiaRequest request = EventoGuiaRequest.builder()
                .eventId(null)
                .numeroGuia("")
                .estado(null)
                .fechaEvento(null)
                .build();

        mockMvc.perform(post("/api/v1/eventos-guia")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
}
