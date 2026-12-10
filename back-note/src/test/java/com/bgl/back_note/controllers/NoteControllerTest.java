package com.bgl.back_note.controllers;

import com.bgl.back_note.dto.NoteRequestDto;
import com.bgl.back_note.dto.NoteResponseDto;
import com.bgl.back_note.dto.ProcessResponseDto;
import com.bgl.back_note.dto.ResponseRisk;
import com.bgl.back_note.enums.RiskState;
import com.bgl.back_note.exceptions.GlobalExceptionHandler;
import com.bgl.back_note.exceptions.NoteNotFoundException;
import com.bgl.back_note.services.NoteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class NoteControllerTest {

    private final NoteService service = mock(NoteService.class);
    private final NoteResponseDto note = new NoteResponseDto(
            "note-1", 42L, 175, 70, true, 6.1, 180.0, 20.0, "Follow-up", RiskState.BORDERLINE);
    private final ResponseRisk response = new ResponseRisk(note, new ProcessResponseDto(RiskState.BORDERLINE));
    private final String body = """
            {"patientId":42,"height":175,"weight":70,"isSmoker":true,"hemoglobin":6.1,
             "cholesterol":180.0,"microalbumin":20.0,"patientNote":"Follow-up","riskState":"NONE"}
            """;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(new NoteController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void getAllReturnsNotes() throws Exception {
        when(service.getAll()).thenReturn(List.of(note));

        mvc.perform(get("/api/notes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("note-1"))
                .andExpect(jsonPath("$[0].patientId").value(42));
        verify(service).getAll();
    }

    @Test
    void getAllByPatientIdReturnsMatchingNotes() throws Exception {
        when(service.getAllByPatientId(42L)).thenReturn(List.of(note));

        mvc.perform(get("/api/notes/patient/42"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].riskState").value("BORDERLINE"));
        verify(service).getAllByPatientId(42L);
    }

    @Test
    void createReturnsRiskAndPassesRequestToService() throws Exception {
        NoteRequestDto request = new NoteRequestDto(42L, 175, 70, true, 6.1, 180.0, 20.0, "Follow-up", RiskState.NONE);
        when(service.create(request)).thenReturn(response);

        mvc.perform(post("/api/notes").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.noteResponseDto.id").value("note-1"))
                .andExpect(jsonPath("$.processResponseDto.riskState").value("BORDERLINE"));
        verify(service).create(request);
    }

    @Test
    void updateReturnsRiskAndPassesIdAndRequestToService() throws Exception {
        NoteRequestDto request = new NoteRequestDto(42L, 175, 70, true, 6.1, 180.0, 20.0, "Follow-up", RiskState.NONE);
        when(service.update("note-1", request)).thenReturn(response);

        mvc.perform(put("/api/notes/note-1").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.noteResponseDto.id").value("note-1"))
                .andExpect(jsonPath("$.processResponseDto.riskState").value("BORDERLINE"));
        verify(service).update("note-1", request);
    }

    @Test
    void deleteReturnsNoContent() throws Exception {
        mvc.perform(delete("/api/notes/note-1")).andExpect(status().isNoContent());
        verify(service).delete("note-1");
    }

    @Test
    void missingNoteReturnsNotFound() throws Exception {
        doThrow(new NoteNotFoundException("missing")).when(service).delete("missing");

        mvc.perform(delete("/api/notes/missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").exists());
    }

    @Test
    void malformedBodyReturnsBadRequestWithoutCallingService() throws Exception {
        mvc.perform(post("/api/notes").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest());
        verify(service, never()).create(any());
    }

    @Test
    void invalidPatientIdReturnsBadRequestWithoutCallingService() throws Exception {
        mvc.perform(get("/api/notes/patient/not-a-number")).andExpect(status().isBadRequest());
        verify(service, never()).getAllByPatientId(any());
    }
}
