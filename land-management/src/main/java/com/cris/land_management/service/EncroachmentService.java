
package com.cris.land_management.service;

import com.cris.land_management.dto.CreateEncroachmentRequest;
import com.cris.land_management.dto.EncroachmentResponse;
import com.cris.land_management.entity.Encroachment;
import com.cris.land_management.entity.LandAsset;
import com.cris.land_management.repository.EncroachmentRepository;
import com.cris.land_management.repository.LandAssetRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class EncroachmentService {

    private final EncroachmentRepository encroachmentRepository;
    private final LandAssetRepository landAssetRepository;

    private static final Set<String> VALID_STATUSES = Set.of(
            "DETECTED",
            "NOTICE_ISSUED",
            "UNDER_LEGAL_ACTION",
            "REMOVED",
            "CLOSED"
    );

    public EncroachmentService(
            EncroachmentRepository encroachmentRepository,
            LandAssetRepository landAssetRepository) {

        this.encroachmentRepository = encroachmentRepository;
        this.landAssetRepository = landAssetRepository;
    }

    // Create encroachment
    @Transactional
    public EncroachmentResponse createEncroachment(
            CreateEncroachmentRequest request) {

        if (encroachmentRepository.existsByCaseNumber(
                request.getCaseNumber())) {
            throw new RuntimeException("Case number already exists");
        }

        LandAsset landAsset = findLandAsset(request.getLandAssetId());

        Encroachment encroachment = new Encroachment();

        copyRequestToEntity(request, encroachment);
        encroachment.setLandAsset(landAsset);
        encroachment.setStatus("DETECTED");

        Encroachment saved =
                encroachmentRepository.save(encroachment);

        return convertToResponse(saved);
    }

    // Get all encroachments
    @Transactional(readOnly = true)
    public List<EncroachmentResponse> getAllEncroachments() {

        return encroachmentRepository.findAll()
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    // Get encroachment by ID
    @Transactional(readOnly = true)
    public EncroachmentResponse getEncroachmentById(Long id) {

        return convertToResponse(findEncroachment(id));
    }

    // Get encroachments for a land asset
    @Transactional(readOnly = true)
    public List<EncroachmentResponse> getByLandAssetId(
            Long landAssetId) {

        findLandAsset(landAssetId);

        return encroachmentRepository
                .findByLandAsset_Id(landAssetId)
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    // Update encroachment details
    @Transactional
    public EncroachmentResponse updateEncroachment(
            Long id,
            CreateEncroachmentRequest request) {

        Encroachment encroachment = findEncroachment(id);

        if (encroachmentRepository.existsByCaseNumberAndIdNot(
                request.getCaseNumber(), id)) {
            throw new RuntimeException("Case number already exists");
        }

        LandAsset landAsset = findLandAsset(request.getLandAssetId());

        copyRequestToEntity(request, encroachment);
        encroachment.setLandAsset(landAsset);

        Encroachment updated =
                encroachmentRepository.save(encroachment);

        return convertToResponse(updated);
    }

    // Update encroachment status
    @Transactional
    public EncroachmentResponse updateStatus(
            Long id,
            String status) {

        String normalizedStatus = status.toUpperCase();

        if (!VALID_STATUSES.contains(normalizedStatus)) {
            throw new RuntimeException("Invalid encroachment status");
        }

        Encroachment encroachment = findEncroachment(id);
        encroachment.setStatus(normalizedStatus);

        return convertToResponse(
                encroachmentRepository.save(encroachment)
        );
    }

    // Find encroachment
    private Encroachment findEncroachment(Long id) {

        return encroachmentRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Encroachment not found"));
    }

    // Find land asset
    private LandAsset findLandAsset(Long id) {

        return landAssetRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Land asset not found"));
    }

    // Copy request fields
    private void copyRequestToEntity(
            CreateEncroachmentRequest request,
            Encroachment encroachment) {

        encroachment.setCaseNumber(request.getCaseNumber());
        encroachment.setDetectionDate(request.getDetectionDate());
        encroachment.setEncroacherName(request.getEncroacherName());
        encroachment.setEncroacherType(request.getEncroacherType());
        encroachment.setOccupiedArea(request.getOccupiedArea());
        encroachment.setAreaUnit(request.getAreaUnit());
        encroachment.setDescription(request.getDescription());
        encroachment.setLocationDetails(request.getLocationDetails());
        encroachment.setNoticeReference(request.getNoticeReference());
        encroachment.setNoticeDate(request.getNoticeDate());
        encroachment.setLegalCaseReference(
                request.getLegalCaseReference());
        encroachment.setRemarks(request.getRemarks());
    }

    // Convert entity to response
    private EncroachmentResponse convertToResponse(
            Encroachment encroachment) {

        LandAsset asset = encroachment.getLandAsset();

        return new EncroachmentResponse(
                encroachment.getId(),
                encroachment.getCaseNumber(),
                asset.getId(),
                asset.getAssetCode(),
                encroachment.getDetectionDate(),
                encroachment.getEncroacherName(),
                encroachment.getEncroacherType(),
                encroachment.getOccupiedArea(),
                encroachment.getAreaUnit(),
                encroachment.getDescription(),
                encroachment.getLocationDetails(),
                encroachment.getNoticeReference(),
                encroachment.getNoticeDate(),
                encroachment.getLegalCaseReference(),
                encroachment.getStatus(),
                encroachment.getRemarks(),
                encroachment.getCreatedAt(),
                encroachment.getUpdatedAt()
        );
    }
}
