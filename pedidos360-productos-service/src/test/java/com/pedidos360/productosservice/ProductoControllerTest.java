package com.pedidos360.productosservice;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pedidos360.productosservice.dto.request.ProductoRequest;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * API REST de productos contra el esquema real (migraciones Flyway sobre H2 en modo
 * PostgreSQL): catálogo inicial, 404, validaciones (400) y conflictos de datos (409).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void listaIncluyeElCatalogoInicialDeFlyway() throws Exception {
        mockMvc.perform(get("/api/productos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(greaterThanOrEqualTo(5)))
                .andExpect(jsonPath("$[*].sku", hasItem("NB-001")));
    }

    @Test
    void productoInexistenteResponde404ConMensaje() throws Exception {
        mockMvc.perform(get("/api/productos/{id}", 999_999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.path").value("/api/productos/999999"));

        crear(put("/api/productos/{id}", 999_999), producto("SKU-NO-EXISTE", "x", 1))
                .andExpect(status().isNotFound());
    }

    @Test
    void precioCeroYStockNegativoResponden400() throws Exception {
        ProductoRequest precioCero = new ProductoRequest("SKU-P0", "X", null, BigDecimal.ZERO, 1, true);
        crear(post("/api/productos"), precioCero)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("precio")));

        crear(post("/api/productos"), producto("SKU-NEG", "X", -1))
                .andExpect(status().isBadRequest());
    }

    @Test
    void jsonMalFormadoResponde400() throws Exception {
        mockMvc.perform(post("/api/productos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sku\": \"SKU-ROTO\", \"precio\": "))
                .andExpect(status().isBadRequest());
    }

    @Test
    void skuDuplicadoResponde409() throws Exception {
        crear(post("/api/productos"), producto("SKU-DUP", "Primero", 1)).andExpect(status().isCreated());

        crear(post("/api/productos"), producto("SKU-DUP", "Segundo", 1))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void aceptaDescripcionDeHasta500Caracteres() throws Exception {
        ProductoRequest larga = new ProductoRequest(
                "SKU-DESC-500", "Producto", "a".repeat(500), new BigDecimal("1000"), 1, true);

        String respuesta = crear(post("/api/productos"), larga)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        // Se relee desde la base: la respuesta del POST sale de la entidad en memoria.
        long id = objectMapper.readTree(respuesta).get("id").asLong();
        mockMvc.perform(get("/api/productos/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.descripcion").value("a".repeat(500)));
    }

    private ResultActions crear(
            org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder builder,
            ProductoRequest body) throws Exception {
        return mockMvc.perform(builder
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)));
    }

    private static ProductoRequest producto(String sku, String nombre, int stock) {
        return new ProductoRequest(sku, nombre, null, new BigDecimal("1000"), stock, true);
    }
}
