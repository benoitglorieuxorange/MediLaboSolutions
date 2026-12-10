package com.bgl.medilabosolutions.backnoteprocess.exceptions;

public class UnsupportedPatientDataException extends RuntimeException {

    public UnsupportedPatientDataException(String sexe) {
        super("Sexe non pris en charge : " + sexe);
    }
}
