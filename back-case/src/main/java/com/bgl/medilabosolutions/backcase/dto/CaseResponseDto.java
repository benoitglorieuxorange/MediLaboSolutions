package com.bgl.medilabosolutions.backcase.dto;

import java.time.LocalDate;

import com.bgl.medilabosolutions.backcase.entities.Adresse;
import com.bgl.medilabosolutions.backcase.enums.Status;
import com.bgl.medilabosolutions.backcase.enums.Sexe;

public record CaseResponseDto(
        Long id,
        String firstName,
        String lastName,
        LocalDate dateNaissance,
        Sexe sexe,
        Adresse adresse,
        String phoneNumber,
        Status status
) {}
