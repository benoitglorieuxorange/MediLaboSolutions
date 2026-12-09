package com.bgl.medilabosolutions.exceptions;

public class UserNotFoundException extends RuntimeException {

    public UserNotFoundException(String message) {
        super("Utilisateur non trouvé : " + message);
    }
}
