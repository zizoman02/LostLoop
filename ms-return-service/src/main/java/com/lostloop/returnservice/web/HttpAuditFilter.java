package com.lostloop.returnservice.web;

import jakarta.servlet.*;
import jakarta.servlet.http.*;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerMapping;

import java.io.IOException;

/** Record only route templates and status; never headers, queries or request bodies. */
@Component
public class HttpAuditFilter extends OncePerRequestFilter {
    private static final Logger LOG = LoggerFactory.getLogger(HttpAuditFilter.class);

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getRequestURI().startsWith("/actuator/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long start = System.nanoTime();
        try {
            chain.doFilter(request, response);
        } finally {
            Object route = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
            LOG.info(
                    "http_request method={} route={} status={} durationMs={}",
                    request.getMethod(),
                    route == null ? "unmapped" : route,
                    response.getStatus(),
                    (System.nanoTime() - start) / 1_000_000);
        }
    }
}
