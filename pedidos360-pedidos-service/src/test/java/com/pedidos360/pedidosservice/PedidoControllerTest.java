package com.pedidos360.pedidosservice;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.pedidos360.pedidosservice.messaging.PedidoEventKafkaProducer;
import com.pedidos360.pedidosservice.messaging.PedidoEventPublisher;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * API REST de pedidos: rutas de error (404, 400) y que un pedido rechazado no
 * publique eventos ni en RabbitMQ ni en Kafka.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PedidoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PedidoEventPublisher eventPublisher;

    @MockBean
    private PedidoEventKafkaProducer kafkaEventProducer;

    @Test
    void listadoResponde200() throws Exception {
        mockMvc.perform(get("/api/pedidos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void pedidoInexistenteResponde404AlConsultarCambiarEstadoYEliminar() throws Exception {
        mockMvc.perform(get("/api/pedidos/{id}", 999_999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
        mockMvc.perform(patch("/api/pedidos/{id}/estado", 999_999)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"CONFIRMADO\"}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/pedidos/{id}", 999_999))
                .andExpect(status().isNotFound());

        verifyNoInteractions(eventPublisher, kafkaEventProducer);
    }

    @Test
    void pedidoConProductoInexistenteResponde404SinPublicarEventos() throws Exception {
        mockMvc.perform(post("/api/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cliente\":\"Ana\",\"items\":[{\"productoId\":999999,\"cantidad\":1}]}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(Matchers.containsString("Producto")));

        verifyNoInteractions(eventPublisher, kafkaEventProducer);
    }

    @Test
    void pedidoSinItemsOConCantidadCeroResponde400() throws Exception {
        mockMvc.perform(post("/api/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cliente\":\"Ana\",\"items\":[]}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cliente\":\"Ana\",\"items\":[{\"productoId\":1,\"cantidad\":0}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(Matchers.containsString("cantidad")));

        verifyNoInteractions(eventPublisher, kafkaEventProducer);
    }

    @Test
    void estadoDesconocidoResponde400() throws Exception {
        mockMvc.perform(patch("/api/pedidos/{id}/estado", 1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"VOLANDO\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El cuerpo de la solicitud no es un JSON válido"));
    }
}
