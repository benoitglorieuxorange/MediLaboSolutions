package com.bgl.medilabosolutions.backcase.seeder;

import java.time.LocalDate;
import java.util.List;

import com.bgl.medilabosolutions.backcase.entities.Adresse;
import com.bgl.medilabosolutions.backcase.entities.CaseEntity;
import com.bgl.medilabosolutions.backcase.enums.Sexe;
import com.bgl.medilabosolutions.backcase.repositories.CaseRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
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
    private final boolean reset;

    public CaseSeeder(CaseRepository caseRepository, @Value("${SEEDER_RESET:false}") boolean reset) {
        this.caseRepository = caseRepository;
        this.reset = reset;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (reset) {
            log.warn("Reinitialisation des dossiers et de leurs adresses activee");
            caseRepository.deleteAll();
            caseRepository.flush();
        } else if (caseRepository.count() != 0) {
            log.info("Dossiers de demonstration non crees : la base contient deja des dossiers");
            return;
        }

        List<CaseEntity> patients = List.of(
                new CaseEntity("Test", "TestNone", LocalDate.of(1966, 12, 31), Sexe.F,
                        new Adresse(1, "Brookside St", null, "Belfort", "90000", "France"), "100-222-3333"),
                new CaseEntity("Test", "TestBorderline", LocalDate.of(1945, 6, 24), Sexe.M,
                        new Adresse(2, "High St", null, "Evry-Courcouronnes", "91000", "France"), "200-333-4444"),
                new CaseEntity("Test", "TestInDanger", LocalDate.of(2004, 6, 18), Sexe.M,
                        new Adresse(3, "Club Road", null, "Nanterre", "92000", "France"), "300-444-5555"),
                new CaseEntity("Test", "TestEarlyOnset", LocalDate.of(2002, 6, 28), Sexe.F,
                        new Adresse(4, "Valley Dr", null, "Bobigny", "93000", "France"), "400-555-6666")
        );
        caseRepository.saveAll(patients);
        log.info("Dossiers de demonstration crees : {}", patients.size());
    }
}
