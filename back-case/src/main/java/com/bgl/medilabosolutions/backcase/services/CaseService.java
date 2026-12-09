package com.bgl.medilabosolutions.backcase.services;

import java.util.List;

import com.bgl.medilabosolutions.backcase.dto.CaseRequestDto;
import com.bgl.medilabosolutions.backcase.dto.CaseResponseDto;

public interface CaseService {

    CaseResponseDto createCase(CaseRequestDto caseRequestDto);

    List<CaseResponseDto> getAllCases();

    List<CaseResponseDto> getAllActiveCases();

    List<CaseResponseDto> getAllArchivedCases();

    CaseResponseDto updateCase(Long id, CaseRequestDto caseRequestDto);
}
