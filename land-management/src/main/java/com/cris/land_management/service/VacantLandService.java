
package com.cris.land_management.service;

import com.cris.land_management.dto.CreateVacantLandRequest;
import com.cris.land_management.dto.UpdateVacantLandRequest;
import com.cris.land_management.dto.VacantLandResponse;
import com.cris.land_management.entity.LandAsset;
import com.cris.land_management.entity.VacantLand;
import com.cris.land_management.repository.LandAssetRepository;
import com.cris.land_management.repository.VacantLandRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@Transactional
public class VacantLandService {

    private final VacantLandRepository vacantLandRepository;
    private final LandAssetRepository landAssetRepository;

    private static final Set<String> VALID_STATUSES = Set.of(
            "AVAILABLE",
            "ALLOCATED",
            "UNDER_DEVELOPMENT",
            "IN_USE"
    );

    public VacantLandService(
            VacantLandRepository vacantLandRepository,
            LandAssetRepository landAssetRepository) {
        this.vacantLandRepository = vacantLandRepository;
        this.landAssetRepository = landAssetRepository;
    }

    public VacantLandResponse create(CreateVacantLandRequest request) {

        if (vacantLandRepository.existsByLandAsset_Id(request.getLandAssetId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This land asset already has a vacant land record"
            );
        }

        LandAsset landAsset = findLandAsset(request.getLandAssetId());

        validateAvailableArea(
                request.getAvailableArea(),
                request.getAreaUnit(),
                landAsset
        );

        VacantLand vacantLand = new VacantLand();
        vacantLand.setLandAsset(landAsset);
        vacantLand.setAvailableArea(request.getAvailableArea());
        vacantLand.setAreaUnit(request.getAreaUnit().trim());
        vacantLand.setLastInspectionDate(request.getLastInspectionDate());
        vacantLand.setProposedUse(request.getProposedUse());
        vacantLand.setRemarks(request.getRemarks());
        vacantLand.setStatus("AVAILABLE");

        return new VacantLandResponse(vacantLandRepository.save(vacantLand));
    }

    @Transactional(readOnly = true)
    public List<VacantLandResponse> getAll() {
        return vacantLandRepository.findAll()
                .stream()
                .map(VacantLandResponse::new)
                .toList();
    }

    @Transactional(readOnly = true)
    public VacantLandResponse getById(Long id) {
        return new VacantLandResponse(findVacantLand(id));
    }

    @Transactional(readOnly = true)
    public VacantLandResponse getByLandAssetId(Long landAssetId) {

        return vacantLandRepository.findByLandAsset_Id(landAssetId)
                .map(VacantLandResponse::new)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No vacant land record found for land asset ID: " + landAssetId
                ));
    }

    public VacantLandResponse update(Long id, UpdateVacantLandRequest request) {

        VacantLand vacantLand = findVacantLand(id);

        if (vacantLandRepository.existsByLandAsset_IdAndIdNot(
                request.getLandAssetId(), id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The selected land asset already has a vacant land record"
            );
        }

        LandAsset landAsset = findLandAsset(request.getLandAssetId());

        // Validate area and unit
        validateAvailableArea(
                request.getAvailableArea(),
                request.getAreaUnit(),
                landAsset
        );


        vacantLand.setLandAsset(landAsset);
        vacantLand.setAvailableArea(request.getAvailableArea());
        vacantLand.setAreaUnit(request.getAreaUnit().trim());
        vacantLand.setLastInspectionDate(request.getLastInspectionDate());
        vacantLand.setProposedUse(request.getProposedUse());
        vacantLand.setRemarks(request.getRemarks());

        // Preserve the existing status during a normal update.
        return new VacantLandResponse(vacantLandRepository.save(vacantLand));
    }

    public VacantLandResponse updateStatus(Long id, String requestedStatus) {

        String status = requestedStatus.trim().toUpperCase(Locale.ROOT);

        if (!VALID_STATUSES.contains(status)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid status. Allowed statuses: " + VALID_STATUSES
            );
        }

        VacantLand vacantLand = findVacantLand(id);
        vacantLand.setStatus(status);

        return new VacantLandResponse(vacantLandRepository.save(vacantLand));
    }

    private VacantLand findVacantLand(Long id) {
        return vacantLandRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Vacant land record not found with ID: " + id
                ));
    }

    private LandAsset findLandAsset(Long id) {
        return landAssetRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Land asset not found with ID: " + id
                ));
    }


    private void validateAvailableArea(
            java.math.BigDecimal availableArea,
            String areaUnit,
            LandAsset landAsset) {

        String requestedUnit = areaUnit.trim().toUpperCase(Locale.ROOT);

        String assetUnit = landAsset.getAreaUnit() == null
                ? ""
                : landAsset.getAreaUnit().trim().toUpperCase(Locale.ROOT);

        if (!requestedUnit.equals(assetUnit)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Vacant land area unit must match the land asset area unit"
            );
        }

        if (landAsset.getArea() == null
                || availableArea.compareTo(landAsset.getArea()) > 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Available area cannot exceed the total land asset area"
            );
        }
    }

}
