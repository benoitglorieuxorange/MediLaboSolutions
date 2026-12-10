package com.bgl.medilabosolutions.backnoteprocess.dto;

import jakarta.validation.constraints.NotNull;

public record ProcessRequestDto(
    @NotNull
    Long patientId,
    Integer height,
    Integer weight,
    boolean isSmoker,
    Double hemoglobin,
    Double cholesterol,
    Double microalbumin,
    String patientNote
) {}
