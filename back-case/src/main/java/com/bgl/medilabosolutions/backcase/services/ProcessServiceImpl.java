package com.bgl.medilabosolutions.backcase.services;

import com.bgl.medilabosolutions.backcase.dto.ProcessRequestDto;
import com.bgl.medilabosolutions.backcase.repositories.CaseRepository;
import org.springframework.stereotype.Service;


@Service
public class ProcessServiceImpl implements ProcessService {


    private final CaseRepository caseRepository;

    public ProcessServiceImpl(CaseRepository caseRepository) {
        this.caseRepository = caseRepository;
    }

    // GetCaseByID
    @Override
    public ProcessRequestDto getCaseById(Long id) {
        var caseEntity = caseRepository.findById(id).orElseThrow(() -> new RuntimeException("Case not found"));
        return new ProcessRequestDto(
                caseEntity.getSexe(),
                caseEntity.getDateNaissance()
        );
    }

}

