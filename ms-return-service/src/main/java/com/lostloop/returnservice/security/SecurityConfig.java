package com.lostloop.returnservice.security;

import jakarta.servlet.DispatcherType;

import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.*;

@Configuration
public class SecurityConfig {
    @Bean
    SecurityFilterChain security(HttpSecurity http) throws Exception {
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(
                jwt -> {
                    Collection<GrantedAuthority> roles = new ArrayList<>();
                    if (jwt.getClaim("realm_access") instanceof Map<?, ?> access
                            && access.get("roles") instanceof Collection<?> names)
                        names.forEach(n -> roles.add(new SimpleGrantedAuthority("ROLE_" + n)));
                    return roles;
                });
        return http.csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(
                        a ->
                                a.dispatcherTypeMatchers(DispatcherType.ERROR)
                                        .permitAll()
                                        .requestMatchers(
                                                HttpMethod.GET,
                                                "/actuator/health",
                                                "/actuator/health/**",
                                                "/actuator/prometheus",
                                                "/actuator/info")
                                        .permitAll()
                                        .requestMatchers(
                                                HttpMethod.PATCH,
                                                "/claims/*/decision",
                                                "/returns/*/complete")
                                        .hasRole("GESTIONNAIRE")
                                        .requestMatchers(HttpMethod.POST, "/returns")
                                        .hasRole("GESTIONNAIRE")
                                        .anyRequest()
                                        .hasAnyRole("ETUDIANT", "GESTIONNAIRE"))
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(converter)))
                .build();
    }
}
