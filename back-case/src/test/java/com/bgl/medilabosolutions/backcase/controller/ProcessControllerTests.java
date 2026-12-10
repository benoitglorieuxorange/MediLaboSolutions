package com.bgl.medilabosolutions.backcase.controller;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.bgl.medilabosolutions.backcase.dto.ProcessRequestDto;
import com.bgl.medilabosolutions.backcase.enums.Sexe;
import com.bgl.medilabosolutions.backcase.exceptions.CaseNotFoundException;
import com.bgl.medilabosolutions.backcase.exceptions.GlobalExceptionHandler;
import com.bgl.medilabosolutions.backcase.services.ProcessService;

class ProcessControllerTests {

    private ProcessService processService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        processService = mock(ProcessService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new ProcessController(processService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void getCaseByIdReturnsSexeAndBirthDate() throws Exception {
        when(processService.getCaseById(1L)).thenReturn(new ProcessRequestDto(Sexe.F, LocalDate.of(1990, 5, 12)));

        mockMvc.perform(get("/api/process/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sexe").value("F"))
                .andExpect(jsonPath("$.dateNaissance").value("1990-05-12"));
    }

    @Test
    void getCaseByIdReturns404WhenCaseDoesNotExist() throws Exception {
        when(processService.getCaseById(99L)).thenThrow(new CaseNotFoundException(99L));

        mockMvc.perform(get("/api/process/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getCaseByIdReturns400WhenIdIsNotNumeric() throws Exception {
        mockMvc.perform(get("/api/process/abc"))
                .andExpect(status().isBadRequest());
    }
}
