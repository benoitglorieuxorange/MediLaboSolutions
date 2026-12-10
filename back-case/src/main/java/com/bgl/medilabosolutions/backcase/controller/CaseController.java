package com.bgl.medilabosolutions.backcase.controller;

import com.bgl.medilabosolutions.backcase.dto.CaseRequestDto;
import com.bgl.medilabosolutions.backcase.dto.CaseResponseDto;
import com.bgl.medilabosolutions.backcase.services.CaseService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PathVariable;


@RestController
@RequestMapping("/cases")
public class CaseController {

    private final CaseService caseService;

    public CaseController(CaseService caseService) {
        this.caseService = caseService;
    }

    @GetMapping
    public ResponseEntity<List<CaseResponseDto>> getAllCases() {
        List<CaseResponseDto> cases = caseService.getAllCases();
        return ResponseEntity.ok(cases);
    }

    @PostMapping
    public ResponseEntity<CaseResponseDto> createCase(@Valid @RequestBody CaseRequestDto caseRequestDto) {
        CaseResponseDto createdCase = caseService.createCase(caseRequestDto);
        return ResponseEntity.ok(createdCase);
    }


    @PutMapping("/{id}")
    public CaseResponseDto updateCase(@PathVariable Long id, @Valid @RequestBody CaseRequestDto caseRequestDto) {
        return caseService.updateCase(id, caseRequestDto);
    }

}
