package com.bgl.medilabosolutions.exceptions;

public class EmailAlreadyUsedException extends RuntimeException {

    public EmailAlreadyUsedException(String email) {
        super("Email déjà utilisé");
    }
}
