
package com.cris.land_management.repository;

import com.cris.land_management.entity.Encroachment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EncroachmentRepository
        extends JpaRepository<Encroachment, Long> {

    boolean existsByCaseNumber(String caseNumber);

    boolean existsByCaseNumberAndIdNot(String caseNumber, Long id);

    Optional<Encroachment> findByCaseNumber(String caseNumber);

    List<Encroachment> findByLandAsset_Id(Long landAssetId);
}
