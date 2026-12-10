package com.bgl.medilabosolutions.backnoteprocess.exceptions;

public class CaseServiceException extends RuntimeException {

    public CaseServiceException(String message) {
        super(message);
    }

    public CaseServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
