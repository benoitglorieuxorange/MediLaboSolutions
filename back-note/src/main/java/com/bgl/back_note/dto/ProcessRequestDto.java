package com.bgl.back_note.dto;

import com.bgl.back_note.enums.RiskState;

public record ProcessRequestDto(
        Long patientId,
        Integer height,
        Integer weight,
        boolean isSmoker,
        Double hemoglobin,
        Double cholesterol,
        Double microalbumin,
        String patientNote,
        RiskState riskState
) {}
