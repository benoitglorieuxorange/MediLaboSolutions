package com.bgl.medilabosolutions.backnoteprocess.services;

import com.bgl.medilabosolutions.backnoteprocess.dto.CaseRequestDto;

import java.util.Optional;

public interface CaseClientRequest {
    Optional<CaseRequestDto> getCaseById(Long id);
}
