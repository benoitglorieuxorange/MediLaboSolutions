package com.bgl.medilabosolutions.backcase.exceptions;

public class CaseNotFoundException extends RuntimeException{
    public CaseNotFoundException (Long id){
        super("Dossier introuvable:" + id);
    }
}
