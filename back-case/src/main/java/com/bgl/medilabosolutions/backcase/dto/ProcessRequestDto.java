package com.bgl.medilabosolutions.backcase.dto;

import com.bgl.medilabosolutions.backcase.enums.Sexe;

import java.time.LocalDate;

public record ProcessRequestDto(
        Sexe sexe,
        LocalDate dateNaissance
) {}
