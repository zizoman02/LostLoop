package com.lostloop.gateway;

import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.*;
import org.springframework.security.web.server.SecurityWebFilterChain;

import java.util.*;

@Configuration
public class SecurityConfig {
    @Bean
    SecurityWebFilterChain security(ServerHttpSecurity http) {
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(
                jwt -> {
                    Collection<GrantedAuthority> roles = new ArrayList<>();
                    if (jwt.getClaim("realm_access") instanceof Map<?, ?> a
                            && a.get("roles") instanceof Collection<?> values)
                        values.forEach(v -> roles.add(new SimpleGrantedAuthority("ROLE_" + v)));
                    return roles;
                });
        return http.csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .authorizeExchange(
                        a ->
                                a.pathMatchers(
                                                "/actuator/health",
                                                "/actuator/health/**",
                                                "/actuator/prometheus")
                                        .permitAll()
                                        .pathMatchers(
                                                HttpMethod.PATCH,
                                                "/api/claims/*/decision",
                                                "/api/returns/*/complete")
                                        .hasRole("GESTIONNAIRE")
                                        .pathMatchers(HttpMethod.POST, "/api/returns")
                                        .hasRole("GESTIONNAIRE")
                                        .pathMatchers("/api/**")
                                        .hasAnyRole("ETUDIANT", "GESTIONNAIRE")
                                        .anyExchange()
                                        .denyAll())
                .oauth2ResourceServer(
                        o ->
                                o.jwt(
                                        j ->
                                                j.jwtAuthenticationConverter(
                                                        new ReactiveJwtAuthenticationConverterAdapter(
                                                                converter))))
                .build();
    }
}
