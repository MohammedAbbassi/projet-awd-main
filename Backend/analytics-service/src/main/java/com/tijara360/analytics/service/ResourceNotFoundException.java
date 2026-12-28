package com.tijara360.analytics.service;

/**
 * Base exception for missing analytics resources. Mapped to a 404
 * {@code application/problem+json} response by {@code GlobalExceptionHandler}.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
