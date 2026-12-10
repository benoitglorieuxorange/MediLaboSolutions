package com.bgl.back_note.services;

import com.bgl.back_note.dto.NoteRequestDto;
import com.bgl.back_note.dto.NoteResponseDto;
import com.bgl.back_note.dto.ProcessRequestDto;
import com.bgl.back_note.dto.ProcessResponseDto;
import com.bgl.back_note.dto.ResponseRisk;
import com.bgl.back_note.entities.NoteEntity;
import com.bgl.back_note.enums.RiskState;
import com.bgl.back_note.exceptions.NoteNotFoundException;
import com.bgl.back_note.repository.NoteRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class NoteServiceImplTest {

    private final NoteRepository repository = mock(NoteRepository.class);
    private final ProcessClient processClient = mock(ProcessClient.class);
    private final NoteServiceImpl service = new NoteServiceImpl(repository, processClient);
    private final NoteRequestDto request = new NoteRequestDto(
            42L, 175, 70, true, 6.1, 180.0, 20.0, "Follow-up", RiskState.NONE);
    private final NoteResponseDto expected = new NoteResponseDto(
            "note-1", 42L, 175, 70, true, 6.1, 180.0, 20.0, "Follow-up", RiskState.BORDERLINE);
    private final ProcessResponseDto processResponse = new ProcessResponseDto(RiskState.BORDERLINE);

    private NoteEntity note() {
        return new NoteEntity("note-1", 42L, 175, 70, true, 6.1, 180.0, 20.0, "Follow-up", RiskState.BORDERLINE);
    }

    @Test
    void getAllMapsNotes() {
        when(repository.findAll()).thenReturn(List.of(note()));
        assertEquals(List.of(expected), service.getAll());
    }

    @Test
    void getAllByPatientIdMapsNotesAndUsesPatientId() {
        when(repository.findByPatientId(42L)).thenReturn(List.of(note()));
        assertEquals(List.of(expected), service.getAllByPatientId(42L));
        verify(repository).findByPatientId(42L);
    }

    @Test
    void getAllReturnsEmptyList() {
        when(repository.findAll()).thenReturn(List.of());
        assertEquals(List.of(), service.getAll());
    }

    @Test
    void getByIdMapsFoundNote() {
        when(repository.findById("note-1")).thenReturn(Optional.of(note()));
        assertEquals(expected, service.getById("note-1"));
    }

    @Test
    void createProcessesBeforeSavingAndReturnsSavedNoteAndRisk() {
        when(processClient.send(any())).thenReturn(processResponse);
        when(repository.save(any(NoteEntity.class))).thenAnswer(invocation -> {
            NoteEntity entity = invocation.getArgument(0);
            entity.setId("note-1");
            return entity;
        });

        ResponseRisk result = service.create(request);

        assertEquals(new ResponseRisk(expected, processResponse), result);
        verify(processClient).send(new ProcessRequestDto(42L, 175, 70, true, 6.1, 180.0, 20.0, "Follow-up", null));
        ArgumentCaptor<NoteEntity> saved = ArgumentCaptor.forClass(NoteEntity.class);
        verify(repository).save(saved.capture());
        assertEquals(RiskState.BORDERLINE, saved.getValue().getRiskState());
        var order = inOrder(processClient, repository);
        order.verify(processClient).send(any());
        order.verify(repository).save(any(NoteEntity.class));
    }

    @Test
    void updateProcessesChangedFieldsAndSavesReturnedRisk() {
        NoteEntity existing = new NoteEntity("note-1", 9L, 160, 60, false, 4.0, 100.0, 5.0, "Old", RiskState.IN_DANGER);
        when(repository.findById("note-1")).thenReturn(Optional.of(existing));
        when(processClient.send(any())).thenReturn(processResponse);
        when(repository.save(any(NoteEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ResponseRisk result = service.update("note-1", request);

        assertEquals(new ResponseRisk(expected, processResponse), result);
        verify(processClient).send(new ProcessRequestDto(42L, 175, 70, true, 6.1, 180.0, 20.0, "Follow-up", RiskState.NONE));
        verify(repository).save(existing);
        assertEquals(RiskState.BORDERLINE, existing.getRiskState());
    }

    @Test
    void deleteRemovesFoundNote() {
        NoteEntity existing = note();
        when(repository.findById("note-1")).thenReturn(Optional.of(existing));
        service.delete("note-1");
        verify(repository).delete(existing);
    }

    @Test
    void missingNoteFailsForReadUpdateAndDeleteWithoutSideEffects() {
        when(repository.findById("missing")).thenReturn(Optional.empty());

        assertThrows(NoteNotFoundException.class, () -> service.getById("missing"));
        assertThrows(NoteNotFoundException.class, () -> service.update("missing", request));
        assertThrows(NoteNotFoundException.class, () -> service.delete("missing"));
        verify(repository, never()).save(any(NoteEntity.class));
        verify(repository, never()).delete(any(NoteEntity.class));
        verifyNoInteractions(processClient);
    }

    @Test
    void processFailurePreventsCreateAndUpdateFromSaving() {
        RuntimeException failure = new RuntimeException("Process unavailable");
        when(processClient.send(any())).thenThrow(failure);
        when(repository.findById("note-1")).thenReturn(Optional.of(note()));

        assertSame(failure, assertThrows(RuntimeException.class, () -> service.create(request)));
        assertSame(failure, assertThrows(RuntimeException.class, () -> service.update("note-1", request)));
        verify(repository, never()).save(any(NoteEntity.class));
    }
}
