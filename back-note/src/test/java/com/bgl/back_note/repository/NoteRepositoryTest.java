package com.bgl.back_note.repository;

import com.bgl.back_note.entities.NoteEntity;
import com.bgl.back_note.enums.RiskState;
import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.convert.MappingMongoConverter;
import org.springframework.data.mongodb.core.convert.NoOpDbRefResolver;
import org.springframework.data.mongodb.core.mapping.MongoMappingContext;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.repository.support.MongoRepositoryFactory;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class NoteRepositoryTest {

    private final MongoOperations operations = mock(MongoOperations.class, RETURNS_DEEP_STUBS);
    private NoteRepository repository;

    @BeforeEach
    void setUp() throws Exception {
        MongoMappingContext context = new MongoMappingContext();
        context.afterPropertiesSet();
        MappingMongoConverter converter = new MappingMongoConverter(NoOpDbRefResolver.INSTANCE, context);
        converter.afterPropertiesSet();
        when(operations.getConverter()).thenReturn(converter);
        repository = new MongoRepositoryFactory(operations).getRepository(NoteRepository.class);
    }

    @Test
    void findByPatientIdBuildsPatientQueryAndReturnsResults() {
        NoteEntity note = new NoteEntity("note-1", 42L, 175, 70, true, 6.1, 180.0, 20.0, "Follow-up", RiskState.NONE);
        when(operations.query(NoteEntity.class).as(NoteEntity.class).matching(any(Query.class)).all())
                .thenReturn(List.of(note));
        clearInvocations(operations.query(NoteEntity.class).as(NoteEntity.class));

        assertEquals(List.of(note), repository.findByPatientId(42L));

        ArgumentCaptor<Query> query = ArgumentCaptor.forClass(Query.class);
        verify(operations.query(NoteEntity.class).as(NoteEntity.class)).matching(query.capture());
        assertEquals(new Document("patientId", 42L), query.getValue().getQueryObject());
    }

    @Test
    void findByPatientIdReturnsEmptyListWhenNoNotesMatch() {
        when(operations.query(NoteEntity.class).as(NoteEntity.class).matching(any(Query.class)).all())
                .thenReturn(List.of());
        clearInvocations(operations.query(NoteEntity.class).as(NoteEntity.class));

        assertEquals(List.of(), repository.findByPatientId(999L));

        ArgumentCaptor<Query> query = ArgumentCaptor.forClass(Query.class);
        verify(operations.query(NoteEntity.class).as(NoteEntity.class)).matching(query.capture());
        assertEquals(new Document("patientId", 999L), query.getValue().getQueryObject());
    }
}
