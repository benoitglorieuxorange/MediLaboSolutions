package com.bgl.medilabosolutions.backnoteprocess.exceptions;

public class PatientNotFoundException extends RuntimeException {

    public PatientNotFoundException(Long patientId) {
        super("Patient introuvable : " + patientId);
    }
}
