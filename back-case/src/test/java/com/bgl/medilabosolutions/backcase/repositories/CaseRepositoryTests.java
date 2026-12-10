package com.bgl.medilabosolutions.backcase.repositories;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import com.bgl.medilabosolutions.backcase.entities.CaseEntity;
import com.bgl.medilabosolutions.backcase.enums.Sexe;
import com.bgl.medilabosolutions.backcase.enums.Status;

@DataJpaTest
class CaseRepositoryTests {

    @Autowired
    private CaseRepository caseRepository;

    private CaseEntity newCase(String firstName, String lastName, LocalDate birth, Status status) {
        CaseEntity e = new CaseEntity(firstName, lastName, birth, Sexe.F, null, "0600000000");
        e.setStatus(status);
        return e;
    }

    @BeforeEach
    void setUp() {
        caseRepository.deleteAll();
        caseRepository.save(newCase("Alice", "Durand", LocalDate.of(1990, 5, 12), Status.ACTIVE));
        caseRepository.save(newCase("Bob", "Martin", LocalDate.of(1985, 1, 3), Status.ARCHIVED));
        caseRepository.save(newCase("Claire", "Durand", LocalDate.of(2000, 7, 9), Status.ARCHIVED));
        caseRepository.flush();
    }

    @Test
    void findByStatusReturnsOnlyMatchingCases() {
        assertThat(caseRepository.findByStatus(Status.ACTIVE)).extracting(CaseEntity::getFirstName)
                .containsExactly("Alice");
        assertThat(caseRepository.findByStatus(Status.ARCHIVED)).extracting(CaseEntity::getFirstName)
                .containsExactlyInAnyOrder("Bob", "Claire");
    }

    @Test
    void findByStatusNotExcludesGivenStatus() {
        assertThat(caseRepository.findByStatusNot(Status.ARCHIVED)).extracting(CaseEntity::getFirstName)
                .containsExactly("Alice");
    }

    @Test
    void findByLastNameIgnoreCaseIsCaseInsensitive() {
        assertThat(caseRepository.findByLastNameIgnoreCase("dURAND")).extracting(CaseEntity::getFirstName)
                .containsExactlyInAnyOrder("Alice", "Claire");
        assertThat(caseRepository.findByLastNameIgnoreCase("inconnu")).isEmpty();
    }

    @Test
    void saveGeneratesId() {
        CaseEntity saved = caseRepository.save(newCase("Denis", "Petit", LocalDate.of(1970, 2, 2), Status.ACTIVE));

        assertThat(saved.getId()).isNotNull();
        assertThat(caseRepository.findById(saved.getId())).isPresent();
    }

    @Test
    void saveRejectsDuplicateFirstNameLastNameAndBirthDate() {
        assertThatThrownBy(() -> caseRepository.saveAndFlush(
                newCase("Alice", "Durand", LocalDate.of(1990, 5, 12), Status.ACTIVE)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
