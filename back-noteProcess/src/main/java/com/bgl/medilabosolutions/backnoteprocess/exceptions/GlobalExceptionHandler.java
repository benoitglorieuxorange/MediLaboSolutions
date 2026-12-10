package com.bgl.medilabosolutions.backnoteprocess.exceptions;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(PatientNotFoundException.class)
    public ResponseEntity<ProblemDetail> handlePatientNotFound(PatientNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, "Patient introuvable", exception.getMessage());
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    public ResponseEntity<ProblemDetail> handleInvalidRequest(Exception exception) {
        return problem(
                HttpStatus.BAD_REQUEST,
                "Requête invalide",
                "Les données de la requête sont absentes ou invalides."
        );
    }

    @ExceptionHandler(UnsupportedPatientDataException.class)
    public ResponseEntity<ProblemDetail> handleUnsupportedPatientData(
            UnsupportedPatientDataException exception
    ) {
        log.error("Données patient non prises en charge", exception);
        return problem(
                HttpStatus.BAD_GATEWAY,
                "Réponse invalide du service des dossiers",
                "Les données du patient reçues ne sont pas prises en charge."
        );
    }

    @ExceptionHandler(CaseServiceUnavailableException.class)
    public ResponseEntity<ProblemDetail> handleCaseServiceUnavailable(
            CaseServiceUnavailableException exception
    ) {
        log.error("Service des dossiers indisponible", exception);
        return problem(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Service des dossiers indisponible",
                "Le service des dossiers est temporairement indisponible."
        );
    }

    @ExceptionHandler(CaseServiceException.class)
    public ResponseEntity<ProblemDetail> handleCaseServiceError(CaseServiceException exception) {
        log.error("Erreur du service des dossiers", exception);
        return problem(
                HttpStatus.BAD_GATEWAY,
                "Erreur du service des dossiers",
                "Une erreur est survenue lors de la communication avec le service des dossiers."
        );
    }

    private ResponseEntity<ProblemDetail> problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return ResponseEntity.status(status).body(problem);
    }
}
