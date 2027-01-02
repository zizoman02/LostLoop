package com.lostloop.returnservice.security;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;

public final class Actor {
    private Actor() {}

    public static long id() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentification requise");
        try {
            return Long.parseLong(jwt.getClaim("uid").toString());
        } catch (RuntimeException ex) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Identite applicative absente");
        }
    }

    public static boolean manager() {
        var a = SecurityContextHolder.getContext().getAuthentication();
        return a != null
                && a.getAuthorities().stream()
                        .anyMatch(r -> r.getAuthority().equals("ROLE_GESTIONNAIRE"));
    }

    public static void owner(long owner) {
        if (!manager() && id() != owner)
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Acces reserve au proprietaire");
    }
}
