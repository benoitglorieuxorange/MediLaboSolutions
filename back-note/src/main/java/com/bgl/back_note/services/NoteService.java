package com.bgl.back_note.services;

import com.bgl.back_note.dto.NoteRequestDto;
import com.bgl.back_note.dto.NoteResponseDto;
import com.bgl.back_note.dto.ResponseRisk;

import java.util.List;

public interface NoteService {

    List<NoteResponseDto> getAll();

    List<NoteResponseDto> getAllByPatientId(Long patientId);

    ResponseRisk create(NoteRequestDto noteRequestDto);

    NoteResponseDto getById(String id);

    ResponseRisk update(String id, NoteRequestDto noteRequestDto);

    void delete(String id);
}
