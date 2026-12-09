package com.bgl.medilabosolutions.backnoteprocess.dto;

public record ProcessRequestDto(
    Long patientId,
    Integer height,
    Integer weight,
    boolean isSmoker,
    Double hemoglobin,
    Double cholesterol,
    Double microalbumin,
    String patientNote
) {}
