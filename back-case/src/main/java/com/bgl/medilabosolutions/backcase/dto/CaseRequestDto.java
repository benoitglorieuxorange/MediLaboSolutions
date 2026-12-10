package com.bgl.medilabosolutions.backcase.dto;

import java.time.LocalDate;

import com.bgl.medilabosolutions.backcase.entities.Adresse;
import com.bgl.medilabosolutions.backcase.enums.Status;
import com.bgl.medilabosolutions.backcase.enums.Sexe;
import jakarta.validation.constraints.NotNull;

public record CaseRequestDto(
        String firstName,
        String lastName,
        @NotNull LocalDate dateNaissance,
        @NotNull Sexe sexe,
        Adresse adresse,
        String phoneNumber,
        Status status
) {}
