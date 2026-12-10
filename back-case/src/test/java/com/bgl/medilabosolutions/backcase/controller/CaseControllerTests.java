package com.bgl.medilabosolutions.backcase.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.bgl.medilabosolutions.backcase.dto.CaseRequestDto;
import com.bgl.medilabosolutions.backcase.dto.CaseResponseDto;
import com.bgl.medilabosolutions.backcase.enums.Sexe;
import com.bgl.medilabosolutions.backcase.enums.Status;
import com.bgl.medilabosolutions.backcase.exceptions.CaseNotFoundException;
import com.bgl.medilabosolutions.backcase.exceptions.GlobalExceptionHandler;
import com.bgl.medilabosolutions.backcase.services.CaseService;

class CaseControllerTests {

    private static final String VALID_BODY = """
            {"firstName":"Alice","lastName":"Durand","dateNaissance":"1990-05-12",
             "sexe":"F","adresse":null,"phoneNumber":"0600000000","status":"ACTIVE"}""";

    private CaseService caseService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        caseService = mock(CaseService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new CaseController(caseService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private CaseResponseDto response(Long id) {
        return new CaseResponseDto(id, "Alice", "Durand", LocalDate.of(1990, 5, 12), Sexe.F, null,
                "0600000000", Status.ACTIVE);
    }

    @Test
    void getAllCasesReturns200WithList() throws Exception {
        when(caseService.getAllCases()).thenReturn(List.of(response(1L), response(2L)));

        mockMvc.perform(get("/cases"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].lastName").value("Durand"));
    }

    @Test
    void createCaseReturnsCreatedDto() throws Exception {
        when(caseService.createCase(any(CaseRequestDto.class))).thenReturn(response(1L));

        mockMvc.perform(post("/cases").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void createCaseReturns400WhenValidationFails() throws Exception {
        String body = """
                {"firstName":"Alice","lastName":"Durand","sexe":"F","status":"ACTIVE"}""";

        mockMvc.perform(post("/cases").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.dateNaissance").exists());
        verifyNoInteractions(caseService);
    }

    @Test
    void createCaseReturns400WhenJsonIsUnreadable() throws Exception {
        mockMvc.perform(post("/cases").contentType(MediaType.APPLICATION_JSON).content("{\"firstName\":"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createCaseReturns400WhenEnumIsUnknown() throws Exception {
        mockMvc.perform(post("/cases").contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY.replace("\"F\"", "\"X\"")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateCaseReturnsUpdatedDto() throws Exception {
        when(caseService.updateCase(eq(1L), any(CaseRequestDto.class))).thenReturn(response(1L));

        mockMvc.perform(put("/cases/1").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void updateCaseReturns404WhenCaseDoesNotExist() throws Exception {
        when(caseService.updateCase(eq(99L), any(CaseRequestDto.class))).thenThrow(new CaseNotFoundException(99L));

        mockMvc.perform(put("/cases/99").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateCaseReturns400WhenIdIsNotNumeric() throws Exception {
        mockMvc.perform(put("/cases/abc").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unexpectedErrorReturns500() throws Exception {
        when(caseService.getAllCases()).thenThrow(new IllegalStateException("boom"));

        mockMvc.perform(get("/cases"))
                .andExpect(status().isInternalServerError());
    }
}
