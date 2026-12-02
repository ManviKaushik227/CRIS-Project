
package com.cris.land_management.repository;

import com.cris.land_management.entity.VacantLand;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface VacantLandRepository extends JpaRepository<VacantLand, Long> {

    boolean existsByLandAsset_Id(Long landAssetId);

    boolean existsByLandAsset_IdAndIdNot(Long landAssetId, Long id);

    Optional<VacantLand> findByLandAsset_Id(Long landAssetId);
}
