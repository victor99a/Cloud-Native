package com.pedidos360.kafkaadminservice.security;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Seguridad del administrador de Kafka: es una API de administración de infraestructura,
 * así que <b>toda</b> operación exige un access token válido del IDaaS con rol
 * {@code ADMIN}. Sin token o con token inválido responde 401; con un rol distinto, 403.
 * Solo el healthcheck de actuator queda público.
 *
 * <p>El JWT se valida igual que en el gateway y el BFF: firma (JWKS), {@code issuer},
 * {@code audience} (Keycloak en {@code aud}, Cognito en {@code client_id}) y que sea
 * un access token.
 */
@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(KeycloakJwtProperties.class)
public class SecurityConfig {

    static final String ROL_ADMIN = "ADMIN";

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        JwtAuthenticationConverter authenticationConverter = new JwtAuthenticationConverter();
        authenticationConverter.setJwtGrantedAuthoritiesConverter(new RolesConverter());

        http
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                .anyRequest().hasRole(ROL_ADMIN))
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt.jwtAuthenticationConverter(authenticationConverter)));
        return http.build();
    }

    @Bean
    public JwtDecoder jwtDecoder(KeycloakJwtProperties props) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(props.jwkSetUri()).build();

        OAuth2TokenValidator<Jwt> audienceValidator = jwt -> {
            boolean audOk = jwt.getAudience() != null && jwt.getAudience().contains(props.audience());
            boolean clientIdOk = props.audience().equals(jwt.getClaimAsString("client_id"));
            return audOk || clientIdOk
                    ? OAuth2TokenValidatorResult.success()
                    : OAuth2TokenValidatorResult.failure(
                            new OAuth2Error("invalid_token", "El audience del token no es válido", null));
        };

        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(props.issuerUri()),
                audienceValidator,
                new AccessTokenValidator()));
        return decoder;
    }
}
