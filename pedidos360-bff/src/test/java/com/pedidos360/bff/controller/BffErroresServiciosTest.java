package com.pedidos360.bff.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.pedidos360.bff.client.PedidoServiceClient;
import com.pedidos360.bff.client.ProductoServiceClient;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

/**
 * Errores de los microservicios a través del BFF: un 4xx se propaga con su código y
 * mensaje (antes respondía 500); un 5xx es 502 y un servicio caído, 503.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BffErroresServiciosTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProductoServiceClient productoServiceClient;

    @MockBean
    private PedidoServiceClient pedidoServiceClient;

    private static HttpClientErrorException error(HttpStatus status, String cuerpo) {
        return HttpClientErrorException.create(status, status.getReasonPhrase(), HttpHeaders.EMPTY,
                cuerpo.getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8);
    }

    @Test
    void productoInexistenteResponde404ConElMensajeDelServicio() throws Exception {
        when(productoServiceClient.findById(999L)).thenThrow(error(HttpStatus.NOT_FOUND,
                "{\"status\":404,\"message\":\"Producto con id 999 no encontrado\"}"));

        mockMvc.perform(get("/api/productos/999").with(rol("OPERADOR")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Producto con id 999 no encontrado"))
                .andExpect(jsonPath("$.path").value("/api/productos/999"));
    }

    @Test
    void skuDuplicadoResponde409() throws Exception {
        when(productoServiceClient.create(any())).thenThrow(error(HttpStatus.CONFLICT,
                "{\"status\":409,\"message\":\"La operación entra en conflicto con los datos existentes\"}"));

        mockMvc.perform(post("/api/productos").with(rol("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sku\":\"NB-001\",\"nombre\":\"x\",\"precio\":1,\"stock\":1,\"activo\":true}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("La operación entra en conflicto con los datos existentes"));
    }

    @Test
    void pedidoInexistenteSinCuerpoJsonResponde404() throws Exception {
        when(pedidoServiceClient.findById(5L)).thenThrow(error(HttpStatus.NOT_FOUND, ""));

        mockMvc.perform(get("/api/pedidos/5").with(rol("CLIENTE")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Not Found"));
    }

    @Test
    void errorInternoDelServicioResponde502() throws Exception {
        when(productoServiceClient.findAll()).thenThrow(
                HttpServerErrorException.create(HttpStatus.INTERNAL_SERVER_ERROR, "boom", HttpHeaders.EMPTY, null, null));

        mockMvc.perform(get("/api/productos").with(rol("ADMIN")))
                .andExpect(status().isBadGateway());
    }

    @Test
    void servicioCaidoResponde503() throws Exception {
        when(productoServiceClient.findAll()).thenThrow(new ResourceAccessException("Connection refused"));

        mockMvc.perform(get("/api/productos").with(rol("ADMIN")))
                .andExpect(status().isServiceUnavailable());
    }

    private static org.springframework.test.web.servlet.request.RequestPostProcessor rol(String rol) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + rol));
    }

    @TestConfiguration
    static class TestConfig {

        @Bean
        @Primary
        JwtDecoder jwtDecoder() {
            return token -> Jwt.withTokenValue(token).header("alg", "none").subject("test-user").build();
        }
    }
}
