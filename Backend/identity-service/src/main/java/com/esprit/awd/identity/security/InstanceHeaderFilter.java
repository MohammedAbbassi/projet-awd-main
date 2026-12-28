package com.esprit.awd.identity.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Adds X-Service-Instance response header so API Gateway load balancing
 * across multiple identity-service instances is directly visible in Swagger/Postman.
 */
@Component
public class InstanceHeaderFilter extends OncePerRequestFilter {

    private final String instanceId;

    public InstanceHeaderFilter(
            @Value("${spring.application.name:identity-service}") String appName,
            @Value("${server.port:8082}") String port) {
        this.instanceId = appName + ":" + port;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        response.setHeader("X-Service-Instance", instanceId);
        filterChain.doFilter(request, response);
    }
}
