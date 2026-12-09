package com.bgl.medilabosolutions.backcase.seeder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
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
        contextRunner.withPropertyValues("app.mode=PROD", "SEEDER_RESET=true")
                .run(context -> assertThat(context).doesNotHaveBean(CaseSeeder.class));
        contextRunner.withPropertyValues("app.mode=MOCKUP")
                .run(context -> assertThat(context).hasSingleBean(CaseSeeder.class));
    }

    @Test
    void createsTheRequestedPatientsOnlyOnceInAnEmptyDatabase() {
        CaseRepository repository = mock(CaseRepository.class);
        List<CaseEntity> stored = new ArrayList<>();
        when(repository.count()).thenAnswer(invocation -> (long) stored.size());
        when(repository.saveAll(any())).thenAnswer(invocation -> {
            Iterable<CaseEntity> patients = invocation.getArgument(0);
            patients.forEach(stored::add);
            return stored;
        });

        CaseSeeder seeder = new CaseSeeder(repository, false);
        seeder.run(new DefaultApplicationArguments());
        seeder.run(new DefaultApplicationArguments());

        assertThat(stored).hasSize(4);
        assertThat(stored).extracting(CaseEntity::getFirstName, CaseEntity::getLastName,
                        CaseEntity::getDateNaissance, CaseEntity::getSexe, CaseEntity::getPhoneNumber)
                .containsExactly(
                        tuple("Test", "TestNone", LocalDate.of(1966, 12, 31), Sexe.F, "100-222-3333"),
                        tuple("Test", "TestBorderline", LocalDate.of(1945, 6, 24), Sexe.M, "200-333-4444"),
                        tuple("Test", "TestInDanger", LocalDate.of(2004, 6, 18), Sexe.M, "300-444-5555"),
                        tuple("Test", "TestEarlyOnset", LocalDate.of(2002, 6, 28), Sexe.F, "400-555-6666"));
        assertThat(stored).extracting(patient -> patient.getAdresse().getNumero(),
                        patient -> patient.getAdresse().getLine1(), patient -> patient.getAdresse().getVille(),
                        patient -> patient.getAdresse().getCodePostal(), patient -> patient.getAdresse().getPays())
                .containsExactly(
                        tuple(1, "Brookside St", "Belfort", "90000", "France"),
                        tuple(2, "High St", "Evry-Courcouronnes", "91000", "France"),
                        tuple(3, "Club Road", "Nanterre", "92000", "France"),
                        tuple(4, "Valley Dr", "Bobigny", "93000", "France"));
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            stored.forEach(patient -> {
                assertThat(validator.validate(patient)).isEmpty();
                assertThat(validator.validate(patient.getAdresse())).isEmpty();
                assertThat(patient.getStatus()).isEqualTo(Status.ACTIVE);
            });
        }
        verify(repository).saveAll(any());
    }

    @Test
    void doesNotSeedWhenAnyPatientAlreadyExists() {
        CaseRepository repository = mock(CaseRepository.class);
        when(repository.count()).thenReturn(1L);

        new CaseSeeder(repository, false).run(new DefaultApplicationArguments());

        verify(repository, never()).deleteAll();
        verify(repository, never()).flush();
        verify(repository, never()).saveAll(any());
    }

    @Test
    void resetDeletesAndFlushesExistingPatientsBeforeRecreatingThemAtEveryStartup() {
        contextRunner.withPropertyValues("app.mode=MOCKUP", "SEEDER_RESET=true")
                .run(context -> {
                    CaseRepository repository = context.getBean(CaseRepository.class);
                    CaseSeeder seeder = context.getBean(CaseSeeder.class);
                    seeder.run(new DefaultApplicationArguments());
                    seeder.run(new DefaultApplicationArguments());

                    var order = inOrder(repository);
                    for (int i = 0; i < 2; i++) {
                        order.verify(repository).deleteAll();
                        order.verify(repository).flush();
                        order.verify(repository).saveAll(any());
                    }
                    verify(repository, never()).count();
                });
    }

    @Test
    void resetIsDisabledByDefault() {
        contextRunner.withPropertyValues("app.mode=MOCKUP")
                .run(context -> {
                    CaseRepository repository = context.getBean(CaseRepository.class);
                    when(repository.count()).thenReturn(1L);
                    context.getBean(CaseSeeder.class).run(new DefaultApplicationArguments());
                    verify(repository, never()).deleteAll();
                    verify(repository, never()).saveAll(any());
                });
    }

    @org.springframework.context.annotation.Configuration(proxyBeanMethods = false)
    @Import(CaseSeeder.class)
    static class SeederConfiguration {
    }
}
