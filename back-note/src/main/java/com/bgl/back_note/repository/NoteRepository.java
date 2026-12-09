package com.bgl.back_note.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import com.bgl.back_note.entities.NoteEntity;

import java.util.List;


public interface NoteRepository extends MongoRepository<NoteEntity, String> {
    // Custom query method to find notes by patientId
    List<NoteEntity> findByPatientId(Long patientId);
}
