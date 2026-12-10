package com.bgl.medilabosolutions.gateway.exceptions;

import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResourceAccessException.class)
    public ProblemDetail handleRoutingFailure(ResourceAccessException ex) {
        log.error("Erreur de connexion au service cible", ex);

        for (Throwable cause = ex.getCause(); cause != null; cause = cause.getCause()) {
            if (cause instanceof SocketTimeoutException || cause instanceof HttpTimeoutException) {
                return ProblemDetail.forStatusAndDetail(HttpStatus.GATEWAY_TIMEOUT,
                        "Le service cible n'a pas répondu à temps");
            }
        }

        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY,
                "Impossible de joindre le service cible");
    }
}
