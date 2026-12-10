package com.bgl.medilabosolutions.backcase.services;


import java.util.List;

import com.bgl.medilabosolutions.backcase.exceptions.CaseNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bgl.medilabosolutions.backcase.dto.CaseRequestDto;
import com.bgl.medilabosolutions.backcase.dto.CaseResponseDto;
import com.bgl.medilabosolutions.backcase.enums.Status;
import com.bgl.medilabosolutions.backcase.mappers.CaseMapper;
import com.bgl.medilabosolutions.backcase.repositories.CaseRepository;

@Service
public class CaseServiceImpl implements CaseService {

    private final CaseRepository caseRepository;
    private final CaseMapper caseMapper;

    public CaseServiceImpl(CaseRepository caseRepository, CaseMapper caseMapper) {
        this.caseRepository = caseRepository;
        this.caseMapper = caseMapper;
    }

    // Create a new case
    @Override
    @Transactional
    public CaseResponseDto createCase(CaseRequestDto caseRequestDto) {
        var caseEntity = caseMapper.toEntity(caseRequestDto);
        caseRepository.save(caseEntity);
        return caseMapper.toDto(caseEntity);
    }


    // Get all cases
    @Override
    @Transactional(readOnly = true)
    public List<CaseResponseDto> getAllCases() {
        return caseRepository.findAll()
                .stream()
                .map(caseMapper::toDto)
                .toList();
    }

    // Get all active cases
    @Override
    @Transactional(readOnly = true)
    public List<CaseResponseDto> getAllActiveCases() {
        return caseRepository.findByStatus(Status.ACTIVE)
                .stream()
                .map(caseMapper::toDto)
                .toList();
    }

    // Get all archived cases
    @Override
    @Transactional(readOnly = true)
    public List<CaseResponseDto> getAllArchivedCases() {
        return caseRepository.findByStatus(Status.ARCHIVED)
                .stream()
                .map(caseMapper::toDto)
                .toList();
    }

    // Update an existing case
    @Override
    @Transactional
    public CaseResponseDto updateCase(Long id, CaseRequestDto caseRequestDto) {
        var caseEntity = caseRepository.findById(id)
                .orElseThrow(() -> new CaseNotFoundException(id));
        caseMapper.updateEntityFromDto(caseRequestDto, caseEntity);
        caseRepository.save(caseEntity);
        return caseMapper.toDto(caseEntity);
    }
}
