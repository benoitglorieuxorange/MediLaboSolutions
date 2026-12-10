package com.bgl.medilabosolutions.backnoteprocess.services;


import com.bgl.medilabosolutions.backnoteprocess.dto.CaseRequestDto;
import com.bgl.medilabosolutions.backnoteprocess.dto.ProcessRequestDto;
import com.bgl.medilabosolutions.backnoteprocess.dto.ProcessResponseDto;
import com.bgl.medilabosolutions.backnoteprocess.enums.RiskState;
import com.bgl.medilabosolutions.backnoteprocess.exceptions.PatientNotFoundException;
import com.bgl.medilabosolutions.backnoteprocess.exceptions.UnsupportedPatientDataException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.Period;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;



@Service
public class ProcessServiceImpl implements ProcessService {


    private static final Logger log = LoggerFactory.getLogger(ProcessServiceImpl.class);

    private final CaseClientRequest caseRequest;
    private final static int MICRO_ALBUMINE_THRESHOLD_LOW = 30;
    private final static int MICRO_ALBUMINE_THRESHOLD_HIGH = 300;
    private final static int HEMOGLOBINE_THRESHOLD = 12;
    private final static int IMC_THRESHOLD_LOW = 18;
    private final static int IMC_THRESHOLD_MED = 25;
    private final static int IMC_THRESHOLD_HIGH = 30;

    private enum trigger {
        HEMOGLOBINE_A1C("Hémoglobine A1C"),
        MICROALBUMINE("Microalbumine"),
        TAILLE("Taille"),
        POIDS("Poids"),
        FUMEUR("Fumeur"),
        FUMEUSE("Fumeuse"),
        ANORMAL("Anormal"),
        CHOLESTEROL("Cholestérol"),
        VERTIGES("Vertiges"),
        RECHUTE("Rechute"),
        REACTION("Réaction"),
        ANTICORPS("Anticorps");

        private final String label;

        trigger(String label) {
            this.label = label;
        }
    }


    public ProcessServiceImpl(CaseClientRequest caseRequest) {
        this.caseRequest = caseRequest;
    }

    @Override
    public ProcessResponseDto getNote(ProcessRequestDto processRequestDto) {


        CaseRequestDto patient = caseRequest.getCaseById(processRequestDto.patientId())
                .orElseThrow(() -> new PatientNotFoundException(processRequestDto.patientId()));


        int age = calculAge(patient.dateNaissance());
        String sexe = patient.sexe();

        int microAlbumineScore = calculMicroAlbumine(processRequestDto.microalbumin());
        int hemoglobineScore = calculHemoglobine(processRequestDto.hemoglobin());
        //int imcScore = calculIMC(processRequestDto.weight(), processRequestDto.height());
        int smokerScore = calculIsSmoker(processRequestDto.isSmoker());
        int occurrenceTriggerScore = calculOccurrenceTrigger(processRequestDto.patientNote());

        Integer imcScore=0;
        int totalScore = microAlbumineScore + hemoglobineScore + imcScore + smokerScore + occurrenceTriggerScore;

        if (totalScore == 0){
            return new ProcessResponseDto(RiskState.NONE);
        }

        // Patient de plus de 30 ans
        if ( age >=30 ){
            if ( totalScore == 8) {
                return new ProcessResponseDto(RiskState.EARLY_ONSET);
            }
            if ( totalScore >= 6 ){
                return new ProcessResponseDto(RiskState.IN_DANGER);
            }
            if ( totalScore >= 2 ){
                return new ProcessResponseDto(RiskState.BORDERLINE);
            }
            return new ProcessResponseDto(RiskState.NONE);    // le cas de 1 trigger n'est pas demandé → NONE
        }

        // Patient de moins de 30 ans

        switch (sexe){
            case "M":
                if ( totalScore >= 5 ){
                    return new ProcessResponseDto(RiskState.EARLY_ONSET);
                }
                if ( totalScore >=3 ){
                    return new ProcessResponseDto(RiskState.IN_DANGER);
                }
                return new ProcessResponseDto(RiskState.NONE);
            case "F":
                if ( totalScore >= 7 ){
                    return new ProcessResponseDto(RiskState.EARLY_ONSET);
                }
                if ( totalScore >= 4 ) {
                    return new ProcessResponseDto(RiskState.BORDERLINE);
                }
                return new ProcessResponseDto(RiskState.NONE);
            default:
                throw new UnsupportedPatientDataException(sexe);
        }

    }

    private Integer calculAge(LocalDate birthDate) {
        return Period.between(birthDate, LocalDate.now()).getYears();
    }

    private int calculMicroAlbumine(Double microAlbumine) {
        if (microAlbumine == null) {
            return 0; // donnée absente : la règle ne s'applique pas
        }
        if (microAlbumine < MICRO_ALBUMINE_THRESHOLD_LOW) {
            return 0;
        } else if (microAlbumine <= MICRO_ALBUMINE_THRESHOLD_HIGH) {
            return 1;
        }
        return 2;
    }

    private int calculHemoglobine(Double hemoglobine) {
        if (hemoglobine == null) {
            return 0;
        }
        return hemoglobine < HEMOGLOBINE_THRESHOLD ? 1 : 0;
    }

    private int calculIMC(Double poids, Double taille) {
        if (poids == null || taille == null || taille <= 0) {
            return 0;
        }
        double tailleEnMetres = taille / 100.0;
        double imc = poids / (tailleEnMetres * tailleEnMetres);

        if (imc < IMC_THRESHOLD_LOW) {
            return 1;
        } else if (imc < IMC_THRESHOLD_MED) {
            return 0;
        } else if (imc < IMC_THRESHOLD_HIGH) {
            return 1;
        }
        return 2;
    }

    private int calculIsSmoker(Boolean isSmoker) {
        return Boolean.TRUE.equals(isSmoker) ? 1 : 0;
    }

    private int calculOccurrenceTrigger(String patientNote) {
        if (patientNote == null || patientNote.isBlank()) {
            return 0;
        }
        String note = patientNote.toLowerCase(java.util.Locale.ROOT);
        int occurrence = 0;
        for (trigger t : trigger.values()) {
            if (note.contains(t.label.toLowerCase(java.util.Locale.ROOT))) {
                occurrence++;

            }
        }
        //return occurrence;
        log.info("Occurrence de triggers dans la note du patient : {}", occurrence);
        return occurrence;
    }


}
