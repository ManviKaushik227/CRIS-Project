
package com.cris.land_management.service;

import com.cris.land_management.dto.CreateLandAssetRequest;
import com.cris.land_management.dto.LandAssetResponse;
import com.cris.land_management.entity.LandAsset;
import com.cris.land_management.repository.LandAssetRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class LandAssetService {

    private final LandAssetRepository landAssetRepository;

    public LandAssetService(LandAssetRepository landAssetRepository) {
        this.landAssetRepository = landAssetRepository;
    }

    // Create land asset
    @Transactional
    public LandAssetResponse createLandAsset(CreateLandAssetRequest request) {

        if (landAssetRepository.existsByAssetCode(request.getAssetCode())) {
            throw new RuntimeException("Asset code already exists");
        }

        LandAsset asset = new LandAsset();
        copyRequestToEntity(request, asset);

        LandAsset savedAsset = landAssetRepository.save(asset);

        return convertToResponse(savedAsset);
    }

    // Get all land assets
    @Transactional(readOnly = true)
    public List<LandAssetResponse> getAllLandAssets() {

        return landAssetRepository.findAll()
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    // Get land asset by ID
    @Transactional(readOnly = true)
    public LandAssetResponse getLandAssetById(Long id) {

        LandAsset asset = findAsset(id);

        return convertToResponse(asset);
    }

    // Update land asset
    @Transactional
    public LandAssetResponse updateLandAsset(
            Long id,
            CreateLandAssetRequest request) {

        LandAsset asset = findAsset(id);

        if (landAssetRepository.existsByAssetCodeAndIdNot(
                request.getAssetCode(), id)) {
            throw new RuntimeException("Asset code already exists");
        }

        copyRequestToEntity(request, asset);

        LandAsset updatedAsset = landAssetRepository.save(asset);

        return convertToResponse(updatedAsset);
    }

    // Activate or deactivate land asset
    @Transactional
    public LandAssetResponse updateLandAssetStatus(Long id, String status) {

        if (!List.of("ACTIVE", "INACTIVE", "UNDER_DISPUTE")
                .contains(status.toUpperCase())) {
            throw new RuntimeException("Invalid land asset status");
        }

        LandAsset asset = findAsset(id);
        asset.setStatus(status.toUpperCase());

        return convertToResponse(landAssetRepository.save(asset));
    }

    // Find asset
    private LandAsset findAsset(Long id) {

        return landAssetRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Land asset not found"));
    }

    // Copy request data into entity
    private void copyRequestToEntity(
            CreateLandAssetRequest request,
            LandAsset asset) {

        asset.setAssetCode(request.getAssetCode());
        asset.setPlotNumber(request.getPlotNumber());
        asset.setZone(request.getZone());
        asset.setDivision(request.getDivision());
        asset.setStation(request.getStation());
        asset.setKhasraNumber(request.getKhasraNumber());
        asset.setSurveyNumber(request.getSurveyNumber());
        asset.setState(request.getState());
        asset.setDistrict(request.getDistrict());
        asset.setVillage(request.getVillage());
        asset.setArea(request.getArea());
        asset.setAreaUnit(request.getAreaUnit());
        asset.setOwnershipType(request.getOwnershipType());
        asset.setAcquisitionDate(request.getAcquisitionDate());
        asset.setLandCategory(request.getLandCategory());
        asset.setLandUse(request.getLandUse());
        asset.setRemarks(request.getRemarks());

        if (request.getStatus() != null &&
                !request.getStatus().isBlank()) {
            asset.setStatus(request.getStatus().toUpperCase());
        } else if (asset.getStatus() == null) {
            asset.setStatus("ACTIVE");
        }
    }

    // Convert entity to response DTO
    private LandAssetResponse convertToResponse(LandAsset asset) {

        return new LandAssetResponse(
                asset.getId(),
                asset.getAssetCode(),
                asset.getPlotNumber(),
                asset.getZone(),
                asset.getDivision(),
                asset.getStation(),
                asset.getKhasraNumber(),
                asset.getSurveyNumber(),
                asset.getState(),
                asset.getDistrict(),
                asset.getVillage(),
                asset.getArea(),
                asset.getAreaUnit(),
                asset.getOwnershipType(),
                asset.getAcquisitionDate(),
                asset.getLandCategory(),
                asset.getLandUse(),
                asset.getStatus(),
                asset.getRemarks(),
                asset.getCreatedAt(),
                asset.getUpdatedAt()
        );
    }
}
