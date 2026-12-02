package com.cris.land_management.service;

import com.cris.land_management.dto.*;
import com.cris.land_management.entity.LandAsset;
import com.cris.land_management.entity.Wayleave;
import com.cris.land_management.repository.DocumentRepository;
import com.cris.land_management.repository.LandAssetRepository;
import com.cris.land_management.repository.WayleaveRepository;

import jakarta.persistence.criteria.Predicate;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class WayleaveService {

    private final WayleaveRepository wayleaveRepository;
    private final LandAssetRepository landAssetRepository;
    private final DocumentRepository documentRepository;

    public WayleaveService(
            WayleaveRepository wayleaveRepository,
            LandAssetRepository landAssetRepository,
            DocumentRepository documentRepository) {

        this.wayleaveRepository = wayleaveRepository;
        this.landAssetRepository = landAssetRepository;
        this.documentRepository = documentRepository;
    }

    @Transactional
    public WayleaveResponse create(WayleaveRequest r) {

        if (wayleaveRepository.existsByWayleaveNumber(r.wayleaveNumber())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Wayleave number already exists");
        }

        Wayleave w = new Wayleave();

        w.setWayleaveNumber(r.wayleaveNumber().trim());

        apply(w, r);

        return toResponse(wayleaveRepository.save(w));
    }

    @Transactional(readOnly = true)
    public List<WayleaveResponse> list(
            Long landAssetId,
            String status,
            String wayleaveType) {

        Specification<Wayleave> spec = (root, query, cb) -> {

            List<Predicate> p = new ArrayList<>();

            if (landAssetId != null) {
                p.add(cb.equal(
                        root.get("landAsset").get("id"),
                        landAssetId));
            }

            if (status != null && !status.isBlank()) {
                p.add(cb.equal(root.get("status"), status));
            }

            if (wayleaveType != null && !wayleaveType.isBlank()) {
                p.add(cb.equal(root.get("wayleaveType"), wayleaveType));
            }

            return cb.and(p.toArray(new Predicate[0]));
        };

        return wayleaveRepository.findAll(
                        spec,
                        Sort.by(Sort.Direction.DESC, "id"))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public WayleaveResponse get(Long id) {
        return toResponse(find(id));
    }

    @Transactional
    public WayleaveResponse update(Long id, WayleaveRequest r) {

        Wayleave w = find(id);

        // wayleaveNumber is immutable after creation.
        apply(w, r);

        return toResponse(wayleaveRepository.save(w));
    }

    @Transactional
    public WayleaveResponse updateStatus(
            Long id,
            WayleaveStatusRequest r) {

        Wayleave w = find(id);

        w.setStatus(r.status());

        if (r.remarks() != null) {
            w.setRemarks(r.remarks());
        }

        return toResponse(wayleaveRepository.save(w));
    }

    @Transactional
    public void delete(Long id) {

        Wayleave wayleave = find(id);

        if (documentRepository.existsByWayleave_Id(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot delete this wayleave because documents are linked to it");
        }

        wayleaveRepository.delete(wayleave);
    }

    @Transactional(readOnly = true)
    public List<WayleaveResponse> expiringWithin(int days) {

        if (days < 1 || days > 3650) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "days must be between 1 and 3650");
        }

        LocalDate today = LocalDate.now();

        return wayleaveRepository
                .findByStatusAndExpiryDateBetweenOrderByExpiryDateAsc(
                        "ACTIVE",
                        today,
                        today.plusDays(days))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // ---------- helpers ----------

    private Wayleave find(Long id) {

        return wayleaveRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Wayleave not found"));
    }

    private void apply(Wayleave w, WayleaveRequest r) {

        if (r.applicationDate() != null
                && r.approvalDate() != null
                && r.approvalDate().isBefore(r.applicationDate())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "approvalDate cannot be before applicationDate");
        }

        if (r.startDate() != null
                && r.expiryDate() != null
                && r.expiryDate().isBefore(r.startDate())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "expiryDate cannot be before startDate");
        }

        LandAsset asset = landAssetRepository.findById(r.landAssetId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Land asset not found"));

        w.setLandAsset(asset);
        w.setApplicantName(r.applicantName());
        w.setApplicantType(r.applicantType());
        w.setWayleaveType(r.wayleaveType());
        w.setPurposeDescription(r.purposeDescription());
        w.setAffectedArea(r.affectedArea());
        w.setAreaUnit(r.areaUnit());
        w.setLengthInMeters(r.lengthInMeters());
        w.setApplicationDate(r.applicationDate());
        w.setApprovalDate(r.approvalDate());
        w.setStartDate(r.startDate());
        w.setExpiryDate(r.expiryDate());
        w.setAnnualFee(r.annualFee());
        w.setStatus(r.status());
        w.setRemarks(r.remarks());
    }

    private WayleaveResponse toResponse(Wayleave w) {

        return new WayleaveResponse(
                w.getId(),
                w.getWayleaveNumber(),
                w.getLandAsset().getId(),
                w.getLandAsset().getAssetCode(),
                w.getApplicantName(),
                w.getApplicantType(),
                w.getWayleaveType(),
                w.getPurposeDescription(),
                w.getAffectedArea(),
                w.getAreaUnit(),
                w.getLengthInMeters(),
                w.getApplicationDate(),
                w.getApprovalDate(),
                w.getStartDate(),
                w.getExpiryDate(),
                w.getAnnualFee(),
                w.getStatus(),
                w.getRemarks(),
                w.getCreatedAt(),
                w.getUpdatedAt()
        );
    }
}