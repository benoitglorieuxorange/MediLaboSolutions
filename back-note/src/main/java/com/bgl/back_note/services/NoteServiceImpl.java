package com.bgl.back_note.services;


import com.bgl.back_note.dto.NoteRequestDto;
import com.bgl.back_note.dto.NoteResponseDto;
import com.bgl.back_note.dto.ProcessResponseDto;
import com.bgl.back_note.dto.ResponseRisk;
import com.bgl.back_note.entities.NoteEntity;
import com.bgl.back_note.exceptions.GlobalExceptionHandler;
import com.bgl.back_note.exceptions.NoteNotFoundException;
import com.bgl.back_note.mapper.NoteMapper;
import com.bgl.back_note.repository.NoteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class NoteServiceImpl implements NoteService {

    private final NoteRepository noteRepository;
    private final ProcessClient processClient;

    public NoteServiceImpl (NoteRepository noteRepository, ProcessClient processClient){
        this.noteRepository = noteRepository;
        this.processClient = processClient;
    }

    // GetAll Notes
    @Override
    @Transactional(readOnly = true)
    public List<NoteResponseDto> getAll() {
        return noteRepository.findAll().stream()
                .map(NoteMapper::toDto)
                .collect(Collectors.toList());
    }

    // GetAll Notes by Patient ID
    @Override
    @Transactional(readOnly = true)
    public List<NoteResponseDto> getAllByPatientId(Long patientId) {
        return noteRepository.findByPatientId(patientId).stream()
                .map(NoteMapper::toDto)
                .collect(Collectors.toList());
    }


    // Create Note
    @Override
    @Transactional
    public ResponseRisk create(NoteRequestDto noteRequestDto) {
        NoteEntity note = NoteMapper.toEntity(noteRequestDto);

        ProcessResponseDto processResponse =
                processClient.send(NoteMapper.toProcessRequestDto(note));

        note.setRiskState(processResponse.riskState());
        NoteEntity savedNote = noteRepository.save(note);

        return new ResponseRisk(NoteMapper.toDto(savedNote), processResponse);
    }

    // Get Note by ID
    @Override
    public NoteResponseDto getById(String id) {
        NoteEntity note = noteRepository.findById(id).orElseThrow(() -> new NoteNotFoundException(id));
        return NoteMapper.toDto(note);
    }

    // Update Note
    @Override
    @Transactional
    public ResponseRisk update(String id, NoteRequestDto noteRequestDto) {

        NoteEntity existingNote = noteRepository.findById(id).orElseThrow(() -> new NoteNotFoundException(id));

        NoteMapper.update(noteRequestDto, existingNote);
        ProcessResponseDto proc =
                processClient.send(NoteMapper.toProcessRequestDto(existingNote));

        existingNote.setRiskState(proc.riskState());

        NoteEntity updatedNote = noteRepository.save(existingNote);
        return new ResponseRisk(NoteMapper.toDto(updatedNote), proc);

    }

    // Delete Note
    @Override
    public void delete(String id) {
        NoteEntity existingNote = noteRepository.findById(id).orElseThrow(() -> new NoteNotFoundException(id));
        noteRepository.delete(existingNote);
    }

}
