package com.bgl.medilabosolutions.backcase.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.bgl.medilabosolutions.backcase.dto.ProcessRequestDto;
import com.bgl.medilabosolutions.backcase.entities.CaseEntity;
import com.bgl.medilabosolutions.backcase.enums.Sexe;
import com.bgl.medilabosolutions.backcase.exceptions.CaseNotFoundException;
import com.bgl.medilabosolutions.backcase.repositories.CaseRepository;

@ExtendWith(MockitoExtension.class)
class ProcessServiceImplTests {

    @Mock
    private CaseRepository caseRepository;

    @InjectMocks
    private ProcessServiceImpl processService;

    @Test
    void getCaseByIdReturnsSexeAndBirthDate() {
        CaseEntity entity = new CaseEntity("Alice", "Durand", LocalDate.of(1990, 5, 12), Sexe.F, null, null);
        when(caseRepository.findById(1L)).thenReturn(Optional.of(entity));

        ProcessRequestDto result = processService.getCaseById(1L);

        assertThat(result.sexe()).isEqualTo(Sexe.F);
        assertThat(result.dateNaissance()).isEqualTo(LocalDate.of(1990, 5, 12));
    }

    @Test
    void getCaseByIdThrowsWhenCaseDoesNotExist() {
        when(caseRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> processService.getCaseById(99L))
                .isInstanceOf(CaseNotFoundException.class);
    }
}
