package com.bgl.medilabosolutions.backnoteprocess.services;

import com.bgl.medilabosolutions.backnoteprocess.dto.CaseRequestDto;
import com.bgl.medilabosolutions.backnoteprocess.dto.ProcessRequestDto;
import com.bgl.medilabosolutions.backnoteprocess.dto.ProcessResponseDto;
import com.bgl.medilabosolutions.backnoteprocess.enums.RiskState;
import com.bgl.medilabosolutions.backnoteprocess.exceptions.PatientNotFoundException;
import com.bgl.medilabosolutions.backnoteprocess.exceptions.UnsupportedPatientDataException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProcessServiceImplTest {

    @Mock
    private CaseClientRequest caseRequest;

    private ProcessServiceImpl processService;

    @BeforeEach
    void setUp() {
        processService = new ProcessServiceImpl(caseRequest);
    }

    @Test
    void returnsNoneWhenNoRiskFactorsArePresent() {
        givenPatient(7L, "M", 40);

        ProcessResponseDto result = processService.getNote(request(7L, null, null, false, null));

        assertEquals(RiskState.NONE, result.riskState());
    }

    @Test
    void classifiesAdultAtBorderlineThreshold() {
        givenPatient(7L, "M", 40);

        ProcessResponseDto result = processService.getNote(request(7L, 30.0, 11.9, false, null));

        assertEquals(RiskState.BORDERLINE, result.riskState());
    }

    @Test
    void classifiesAdultAtEarlyOnsetThreshold() {
        givenPatient(7L, "F", 40);

        ProcessResponseDto result = processService.getNote(request(
                7L, 301.0, 11.9, true, "Hémoglobine A1C, Microalbumine, Taille, Poids"
        ));

        assertEquals(RiskState.EARLY_ONSET, result.riskState());
    }

    @Test
    void appliesMaleThresholdForPatientsUnderThirty() {
        givenPatient(7L, "M", 20);

        ProcessResponseDto result = processService.getNote(request(7L, 30.0, null, true, "Vertiges"));

        assertEquals(RiskState.IN_DANGER, result.riskState());
    }

    @Test
    void appliesFemaleThresholdForPatientsUnderThirty() {
        givenPatient(7L, "F", 20);

        ProcessResponseDto result = processService.getNote(request(7L, 30.0, null, true, "Vertiges, Poids"));

        assertEquals(RiskState.BORDERLINE, result.riskState());
    }

    @Test
    void throwsWhenPatientCannotBeFound() {
        when(caseRequest.getCaseById(404L)).thenReturn(Optional.empty());

        PatientNotFoundException exception = assertThrows(
                PatientNotFoundException.class,
                () -> processService.getNote(request(404L, null, null, false, null))
        );

        assertEquals("Patient introuvable : 404", exception.getMessage());
    }

    @Test
    void throwsWhenPatientSexIsNotSupported() {
        givenPatient(7L, "X", 20);

        assertThrows(
                UnsupportedPatientDataException.class,
                () -> processService.getNote(request(7L, null, null, true, null))
        );
    }

    private void givenPatient(Long id, String sexe, int age) {
        when(caseRequest.getCaseById(id)).thenReturn(Optional.of(
                new CaseRequestDto(sexe, LocalDate.now().minusYears(age))
        ));
    }

    private ProcessRequestDto request(
            Long patientId,
            Double microalbumin,
            Double hemoglobin,
            boolean isSmoker,
            String patientNote
    ) {
        return new ProcessRequestDto(patientId, null, null, isSmoker, hemoglobin, null, microalbumin, patientNote);
    }
}
