package com.esprit.awd.marketing.exception;

/**
 * Exception levee lorsqu'un microservice amont (ex. store-service) est indisponible en mode strict.
 */
public class UpstreamServiceException extends RuntimeException {
    public UpstreamServiceException(String message) {
        super(message);
    }

    public UpstreamServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
