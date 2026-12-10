package com.bgl.medilabosolutions.backnoteprocess.exceptions;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler exceptionHandler = new GlobalExceptionHandler();

    @Test
    void mapsMissingPatientToNotFound() {
        ResponseEntity<ProblemDetail> response =
                exceptionHandler.handlePatientNotFound(new PatientNotFoundException(42L));

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND.value(), response.getBody().getStatus());
        assertEquals("Patient introuvable : 42", response.getBody().getDetail());
    }

    @Test
    void mapsUnreadableRequestToBadRequest() {
        ResponseEntity<ProblemDetail> response =
                exceptionHandler.handleInvalidRequest(new HttpMessageNotReadableException(
                        "invalid JSON", new MockHttpInputMessage(new byte[0])
                ));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST.value(), response.getBody().getStatus());
    }

    @Test
    void mapsUnsupportedPatientDataToBadGatewayWithoutExposingInternalDetails() {
        ResponseEntity<ProblemDetail> response =
                exceptionHandler.handleUnsupportedPatientData(new UnsupportedPatientDataException("X"));

        assertEquals(HttpStatus.BAD_GATEWAY, response.getStatusCode());
        assertEquals(
                "Les données du patient reçues ne sont pas prises en charge.",
                response.getBody().getDetail()
        );
    }

    @Test
    void mapsCaseServiceFailuresToBadGatewayAndUnavailableToServiceUnavailable() {
        ResponseEntity<ProblemDetail> gatewayResponse = exceptionHandler.handleCaseServiceError(
                new CaseServiceException("internal detail", new RuntimeException("cause"))
        );
        ResponseEntity<ProblemDetail> unavailableResponse = exceptionHandler.handleCaseServiceUnavailable(
                new CaseServiceUnavailableException("internal detail", new RuntimeException("cause"))
        );

        assertEquals(HttpStatus.BAD_GATEWAY, gatewayResponse.getStatusCode());
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, unavailableResponse.getStatusCode());
        assertEquals(
                "Une erreur est survenue lors de la communication avec le service des dossiers.",
                gatewayResponse.getBody().getDetail()
        );
    }
}
