package com.bgl.medilabosolutions.backnoteprocess.controller;

import com.bgl.medilabosolutions.backnoteprocess.dto.ProcessRequestDto;
import com.bgl.medilabosolutions.backnoteprocess.dto.ProcessResponseDto;
import com.bgl.medilabosolutions.backnoteprocess.enums.RiskState;
import com.bgl.medilabosolutions.backnoteprocess.services.CaseClientRequest;
import com.bgl.medilabosolutions.backnoteprocess.services.ProcessService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProcessControllerTest {

    @Mock
    private ProcessService processService;

    @Mock
    private CaseClientRequest caseRequest;

    @Test
    void getNoteReturnsServiceResultAndForwardsRequest() {
        ProcessRequestDto request = new ProcessRequestDto(
                42L, 170, 70, true, 11.5, 180.0, 35.0, "Vertiges"
        );
        ProcessResponseDto expected = new ProcessResponseDto(RiskState.BORDERLINE);
        when(processService.getNote(request)).thenReturn(expected);

        ResponseEntity<ProcessResponseDto> response =
                new ProcessController(processService, caseRequest).getNote(request);

        org.junit.jupiter.api.Assertions.assertEquals(200, response.getStatusCode().value());
        org.junit.jupiter.api.Assertions.assertEquals(expected, response.getBody());
        verify(processService).getNote(request);
    }
}
