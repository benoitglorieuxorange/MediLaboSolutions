package com.bgl.medilabosolutions.backcase.mappers;

import org.springframework.stereotype.Component;

import com.bgl.medilabosolutions.backcase.dto.CaseRequestDto;
import com.bgl.medilabosolutions.backcase.dto.CaseResponseDto;
import com.bgl.medilabosolutions.backcase.entities.CaseEntity;


@Component
public class CaseMapper {

    public CaseResponseDto toDto(CaseEntity entity) {
        if (entity == null) {
            return null;
        }
        return new CaseResponseDto(
                entity.getId(),
                entity.getFirstName(),
                entity.getLastName(),
                entity.getDateNaissance(),
                entity.getSexe(),
                entity.getAdresse(),
                entity.getPhoneNumber(),
                entity.getStatus()
        );
    }

    public CaseEntity toEntity(CaseRequestDto dto) {
        if (dto == null) {
            return null;
        }
        CaseEntity entity = new CaseEntity();
        entity.setFirstName(dto.firstName());
        entity.setLastName(dto.lastName());
        entity.setDateNaissance(dto.dateNaissance());
        entity.setSexe(dto.sexe());
        entity.setAdresse(dto.adresse());
        entity.setPhoneNumber(dto.phoneNumber());
        entity.setStatus(dto.status());
        return entity;
    }

    public void updateEntityFromDto(CaseRequestDto dto, CaseEntity entity) {
        if (dto == null || entity == null) {
            return;
        }
        entity.setFirstName(dto.firstName());
        entity.setLastName(dto.lastName());
        entity.setDateNaissance(dto.dateNaissance());
        entity.setSexe(dto.sexe());
        entity.setAdresse(dto.adresse());
        entity.setPhoneNumber(dto.phoneNumber());
        entity.setStatus(dto.status());
    }



}
