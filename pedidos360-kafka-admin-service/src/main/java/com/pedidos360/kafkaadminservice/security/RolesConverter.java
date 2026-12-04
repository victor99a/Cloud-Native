package com.pedidos360.kafkaadminservice.security;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Convierte los roles del JWT en authorities {@code ROLE_*} de Spring Security:
 * {@code realm_access.roles} y {@code roles} (Keycloak) y {@code cognito:groups} (Cognito).
 */
public class RolesConverter implements Converter<Jwt, Collection<GrantedAuthority>> {

    @Override
    public Collection<GrantedAuthority> convert(Jwt jwt) {
        Set<String> roles = new LinkedHashSet<>();
        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        if (realmAccess != null && realmAccess.get("roles") instanceof List<?> list) {
            list.stream().filter(String.class::isInstance).map(String.class::cast).forEach(roles::add);
        }
        roles.addAll(nullSafe(jwt.getClaimAsStringList("roles")));
        roles.addAll(nullSafe(jwt.getClaimAsStringList("cognito:groups")));
        return roles.stream()
                .map(role -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + role))
                .toList();
    }

    private static List<String> nullSafe(List<String> value) {
        return value == null ? List.of() : value;
    }
}
