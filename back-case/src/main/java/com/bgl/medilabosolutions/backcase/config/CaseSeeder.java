package com.bgl.medilabosolutions.backcase.config;

import java.time.LocalDate;

import com.bgl.medilabosolutions.backcase.entities.Adresse;
import com.bgl.medilabosolutions.backcase.entities.CaseEntity;
import com.bgl.medilabosolutions.backcase.enums.Sexe;
import com.bgl.medilabosolutions.backcase.repositories.CaseRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "app.mode", havingValue = "MOCKUP")
public class CaseSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CaseSeeder.class);
    private final CaseRepository caseRepository;

    public CaseSeeder(CaseRepository caseRepository) {
        this.caseRepository = caseRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        int created = 0;
        for (int i = 1; i <= 15; i++) {
            String firstName = "Patient";
            String lastName = String.format("Demo%02d", i);
            LocalDate dateNaissance = LocalDate.of(1970 + i, 1, 1);
            if (!caseRepository.existsByLastNameAndFirstNameAndDateNaissance(lastName, firstName, dateNaissance)) {
                Adresse adresse = new Adresse(i, "rue de la Demonstration", null, "Paris", "75001", "France");
                CaseEntity patient = new CaseEntity(firstName, lastName, dateNaissance,
                        i % 2 == 0 ? Sexe.F : Sexe.M, adresse, String.format("060000%04d", i));
                caseRepository.save(patient);
                created++;
            }
        }
        log.info("Dossiers de demonstration crees : {}", created);
    }
}
