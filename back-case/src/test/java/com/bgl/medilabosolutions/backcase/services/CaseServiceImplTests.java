package com.bgl.medilabosolutions.backcase.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import com.bgl.medilabosolutions.backcase.dto.CaseRequestDto;
import com.bgl.medilabosolutions.backcase.dto.CaseResponseDto;
import com.bgl.medilabosolutions.backcase.entities.CaseEntity;
import com.bgl.medilabosolutions.backcase.enums.Sexe;
import com.bgl.medilabosolutions.backcase.enums.Status;
import com.bgl.medilabosolutions.backcase.exceptions.CaseNotFoundException;
import com.bgl.medilabosolutions.backcase.mappers.CaseMapper;
import com.bgl.medilabosolutions.backcase.repositories.CaseRepository;

@ExtendWith(MockitoExtension.class)
class CaseServiceImplTests {

    @Mock
    private CaseRepository caseRepository;

    @Spy
    private CaseMapper caseMapper = new CaseMapper();

    @InjectMocks
    private CaseServiceImpl caseService;

    private CaseRequestDto request(String lastName, Status status) {
        return new CaseRequestDto("Alice", lastName, LocalDate.of(1990, 5, 12), Sexe.F, null, "0600000000", status);
    }

    private CaseEntity entity(Long id, String lastName, Status status) {
        CaseEntity e = new CaseEntity("Alice", lastName, LocalDate.of(1990, 5, 12), Sexe.F, null, "0600000000");
        e.setId(id);
        e.setStatus(status);
        return e;
    }

    @Test
    void createCaseSavesAndReturnsDto() {
        CaseResponseDto result = caseService.createCase(request("Durand", Status.ACTIVE));

        verify(caseRepository).save(any(CaseEntity.class));
        assertThat(result.lastName()).isEqualTo("Durand");
        assertThat(result.status()).isEqualTo(Status.ACTIVE);
    }

    @Test
    void getAllCasesMapsEveryEntity() {
        when(caseRepository.findAll()).thenReturn(List.of(entity(1L, "Durand", Status.ACTIVE),
                entity(2L, "Martin", Status.ARCHIVED)));

        List<CaseResponseDto> result = caseService.getAllCases();

        assertThat(result).extracting(CaseResponseDto::id).containsExactly(1L, 2L);
    }

    @Test
    void getAllActiveCasesQueriesActiveStatus() {
        when(caseRepository.findByStatus(Status.ACTIVE)).thenReturn(List.of(entity(1L, "Durand", Status.ACTIVE)));

        assertThat(caseService.getAllActiveCases()).hasSize(1);
        verify(caseRepository).findByStatus(Status.ACTIVE);
    }

    @Test
    void getAllArchivedCasesQueriesArchivedStatus() {
        when(caseRepository.findByStatus(Status.ARCHIVED)).thenReturn(List.of());

        assertThat(caseService.getAllArchivedCases()).isEmpty();
        verify(caseRepository).findByStatus(Status.ARCHIVED);
    }

    @Test
    void updateCaseAppliesChangesAndSaves() {
        CaseEntity existing = entity(1L, "Durand", Status.ACTIVE);
        when(caseRepository.findById(1L)).thenReturn(Optional.of(existing));

        CaseResponseDto result = caseService.updateCase(1L, request("Martin", Status.ARCHIVED));

        verify(caseRepository).save(existing);
        assertThat(result.id()).isEqualTo(1L);
        assertThat(result.lastName()).isEqualTo("Martin");
        assertThat(result.status()).isEqualTo(Status.ARCHIVED);
    }

    @Test
    void updateCaseThrowsWhenCaseDoesNotExist() {
        when(caseRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> caseService.updateCase(99L, request("Martin", Status.ACTIVE)))
                .isInstanceOf(CaseNotFoundException.class)
                .hasMessageContaining("99");
        verify(caseRepository, never()).save(any());
    }
}
