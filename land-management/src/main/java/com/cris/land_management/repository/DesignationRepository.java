
package com.cris.land_management.repository;

import com.cris.land_management.entity.Designation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DesignationRepository
        extends JpaRepository<Designation, Long> {

    Optional<Designation> findByDesignationName(String designationName);

    boolean existsByDesignationName(String designationName);
}
