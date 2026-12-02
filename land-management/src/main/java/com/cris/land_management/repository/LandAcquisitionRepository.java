package com.cris.land_management.repository;

import com.cris.land_management.entity.LandAcquisition;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LandAcquisitionRepository
        extends JpaRepository<LandAcquisition, Long> {

    boolean existsByCaseNumber(String caseNumber);

    boolean existsByCaseNumberAndIdNot(String caseNumber, Long id);

    Optional<LandAcquisition> findByCaseNumber(String caseNumber);
}