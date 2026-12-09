package com.bgl.medilabosolutions.backcase.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.bgl.medilabosolutions.backcase.entities.CaseEntity;
import com.bgl.medilabosolutions.backcase.enums.Sexe;
import com.bgl.medilabosolutions.backcase.enums.Status;
import com.bgl.medilabosolutions.backcase.repositories.CaseRepository;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Import;

class CaseSeederTests {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(SeederConfiguration.class)
            .withBean(CaseRepository.class, () -> mock(CaseRepository.class));

    @Test
    void seederIsEnabledOnlyInMockupMode() {
        contextRunner.run(context -> assertThat(context).doesNotHaveBean(CaseSeeder.class));
        contextRunner.withPropertyValues("app.mode=PROD")
                .run(context -> assertThat(context).doesNotHaveBean(CaseSeeder.class));
        contextRunner.withPropertyValues("app.mode=MOCKUP")
                .run(context -> assertThat(context).hasSingleBean(CaseSeeder.class));
    }

    @Test
    void createsExactlyFifteenDistinctPatientsInAnEmptyDatabase() {
        CaseRepository repository = mock(CaseRepository.class);
        List<CaseEntity> stored = new ArrayList<>();
        when(repository.save(any(CaseEntity.class))).thenAnswer(invocation -> {
            CaseEntity patient = invocation.getArgument(0);
            stored.add(patient);
            return patient;
        });

        new CaseSeeder(repository).run(new DefaultApplicationArguments());

        assertThat(stored).hasSize(15);
        assertThat(stored).extracting(CaseEntity::getLastName).doesNotHaveDuplicates();
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            stored.forEach(patient -> {
                assertThat(validator.validate(patient)).isEmpty();
                assertThat(validator.validate(patient.getAdresse())).isEmpty();
                assertThat(patient.getStatus()).isEqualTo(Status.ACTIVE);
            });
        }
    }

    @Test
    void createsValidPatientsWithoutDuplicatesOrOverwritingExistingPatients() {
        CaseRepository repository = mock(CaseRepository.class);
        List<CaseEntity> stored = new ArrayList<>();
        CaseEntity existing = new CaseEntity("Patient", "Demo01", LocalDate.of(1971, 1, 1),
                Sexe.F, null, null);
        stored.add(existing);
        when(repository.existsByLastNameAndFirstNameAndDateNaissance(anyString(), anyString(), any(LocalDate.class)))
                .thenAnswer(invocation -> stored.stream().anyMatch(patient ->
                        patient.getLastName().equals(invocation.getArgument(0))
                                && patient.getFirstName().equals(invocation.getArgument(1))
                                && patient.getDateNaissance().equals(invocation.getArgument(2))));
        when(repository.save(any(CaseEntity.class))).thenAnswer(invocation -> {
            CaseEntity patient = invocation.getArgument(0);
            stored.add(patient);
            return patient;
        });

        CaseSeeder seeder = new CaseSeeder(repository);
        seeder.run(new DefaultApplicationArguments());
        seeder.run(new DefaultApplicationArguments());

        assertThat(stored).hasSize(15);
        assertThat(stored.get(0)).isSameAs(existing);
        assertThat(existing.getAdresse()).isNull();
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            stored.stream().skip(1).forEach(patient -> {
                assertThat(validator.validate(patient)).isEmpty();
                assertThat(validator.validate(patient.getAdresse())).isEmpty();
                assertThat(patient.getStatus()).isEqualTo(Status.ACTIVE);
            });
        }
    }

    @org.springframework.context.annotation.Configuration(proxyBeanMethods = false)
    @Import(CaseSeeder.class)
    static class SeederConfiguration {
    }
}
