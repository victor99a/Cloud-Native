package com.pedidos360.adminservice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.pedidos360.adminservice.controller.RabbitAdminController;
import com.pedidos360.adminservice.security.AccessTokenValidator;
import com.pedidos360.adminservice.security.RolesConverter;
import com.pedidos360.adminservice.security.SecurityConfig;
import com.pedidos360.adminservice.service.RabbitAdminService;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Seguridad del administrador de RabbitMQ: sin token 401, con un rol distinto de ADMIN 403 y con
 * ADMIN (Keycloak {@code realm_access} o Cognito {@code cognito:groups}) acceso permitido.
 */
@WebMvcTest(RabbitAdminController.class)
@Import(SecurityConfig.class)
class SeguridadAdminTest {

    private static final String URL = "/api/v1/admin/queues/demo.queue";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RabbitAdminService adminService;

    @MockBean
    private JwtDecoder jwtDecoder;

    @Test
    void sinTokenResponde401() throws Exception {
        mockMvc.perform(delete(URL)).andExpect(status().isUnauthorized());
    }

    @Test
    void rolDistintoDeAdminResponde403() throws Exception {
        mockMvc.perform(delete(URL).with(jwt()
                        .jwt(j -> j.claim("cognito:groups", List.of("OPERADOR")))
                        .authorities(new RolesConverter())))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminDeCognitoTieneAcceso() throws Exception {
        mockMvc.perform(delete(URL).with(jwt()
                        .jwt(j -> j.claim("cognito:groups", List.of("ADMIN")))
                        .authorities(new RolesConverter())))
                .andExpect(status().isNoContent());
    }

    @Test
    void adminDeKeycloakTieneAcceso() throws Exception {
        mockMvc.perform(delete(URL).with(jwt()
                        .jwt(j -> j.claim("realm_access", Map.of("roles", List.of("ADMIN"))))
                        .authorities(new RolesConverter())))
                .andExpect(status().isNoContent());
    }

    @Test
    void rechazaIdTokens() {
        AccessTokenValidator validator = new AccessTokenValidator();

        assertThat(validator.validate(token("token_use", "id")).hasErrors()).isTrue();
        assertThat(validator.validate(token("typ", "ID")).hasErrors()).isTrue();
        assertThat(validator.validate(token("token_use", "access")).hasErrors()).isFalse();
    }

    private static Jwt token(String claim, String valor) {
        return Jwt.withTokenValue("t").header("alg", "RS256").claim(claim, valor)
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60)).build();
    }
}
