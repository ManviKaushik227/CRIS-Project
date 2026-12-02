package com.cris.land_management.repository;

import com.cris.land_management.entity.Wayleave;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.LocalDate;
import java.util.List;

public interface WayleaveRepository
        extends JpaRepository<Wayleave, Long>, JpaSpecificationExecutor<Wayleave> {

    boolean existsByWayleaveNumber(String wayleaveNumber);

    List<Wayleave> findByStatusAndExpiryDateBetweenOrderByExpiryDateAsc(
            String status, LocalDate from, LocalDate to);
}