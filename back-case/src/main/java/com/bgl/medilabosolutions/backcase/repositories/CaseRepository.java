package com.bgl.medilabosolutions.backcase.repositories;

import com.bgl.medilabosolutions.backcase.entities.CaseEntity;
import com.bgl.medilabosolutions.backcase.enums.Status;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CaseRepository extends JpaRepository<CaseEntity, Long> {
    List<CaseEntity> findByLastNameIgnoreCase(String lastName);
    List<CaseEntity> findByStatusNot(Status status);
    List<CaseEntity> findByStatus(Status status);
}
