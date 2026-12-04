package com.pedidos360.kafkaadminservice.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Parámetros de validación del JWT del IDaaS (Keycloak en local, Amazon Cognito en AWS).
 * Centralizados en {@code application.yml} (prefijo {@code app.security.keycloak}).
 */
@ConfigurationProperties(prefix = "app.security.keycloak")
public record KeycloakJwtProperties(
        String issuerUri,
        String jwkSetUri,
        String audience
) {
}
