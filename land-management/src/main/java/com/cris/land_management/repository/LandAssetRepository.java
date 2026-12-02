
package com.cris.land_management.repository;

import com.cris.land_management.entity.LandAsset;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LandAssetRepository
        extends JpaRepository<LandAsset, Long> {

    boolean existsByAssetCode(String assetCode);

    boolean existsByAssetCodeAndIdNot(String assetCode, Long id);

    Optional<LandAsset> findByAssetCode(String assetCode);
}
