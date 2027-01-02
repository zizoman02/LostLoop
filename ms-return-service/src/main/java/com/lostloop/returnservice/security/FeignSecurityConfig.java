package com.lostloop.returnservice.security;

import feign.*;
import feign.codec.ErrorDecoder;

import org.springframework.context.annotation.*;
import org.springframework.http.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

@Configuration
public class FeignSecurityConfig {
    @Bean
    RequestInterceptor bearer() {
        return request -> {
            var a = SecurityContextHolder.getContext().getAuthentication();
            if (!(a instanceof JwtAuthenticationToken jwt))
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "JWT requis");
            request.removeHeader("Authorization");
            request.header("Authorization", "Bearer " + jwt.getToken().getTokenValue());
        };
    }

    @Bean
    ErrorDecoder errors() {
        var delegate = new ErrorDecoder.Default();
        return (method, response) ->
                response.status() >= 400 && response.status() < 500
                        ? new ResponseStatusException(
                                HttpStatusCode.valueOf(response.status()),
                                "Reference distante refusee ou introuvable")
                        : delegate.decode(method, response);
    }
}
