
package com.cris.land_management.service;

import com.cris.land_management.dto.*;
import com.cris.land_management.entity.LandAcquisition;
import com.cris.land_management.repository.LandAcquisitionRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;

@Service
@Transactional
public class LandAcquisitionService {

    private final LandAcquisitionRepository repository;

    private static final Set<String> VALID_STATUSES = Set.of(
            "PROPOSED",
            "UNDER_REVIEW",
            "APPROVED",
            "NEGOTIATION",
            "COMPENSATION_PENDING",
            "COMPENSATION_PAID",
            "POSSESSION_TAKEN",
            "COMPLETED",
            "REJECTED"
    );

    public LandAcquisitionService(
            LandAcquisitionRepository repository) {
        this.repository = repository;
    }

    // CREATE
    public LandAcquisitionResponse create(
            CreateLandAcquisitionRequest request) {

        String caseNumber = request.getCaseNumber().trim();

        if (repository.existsByCaseNumber(caseNumber)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Acquisition case number already exists"
            );
        }

        LandAcquisition acquisition = new LandAcquisition();

        acquisition.setCaseNumber(caseNumber);
        applyCreateRequest(acquisition, request);

        acquisition.setStatus("PROPOSED");

        validateDates(acquisition);

        return toResponse(repository.save(acquisition));
    }

    // GET ALL
    @Transactional(readOnly = true)
    public List<LandAcquisitionResponse> getAll() {
        return repository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // GET BY ID
    @Transactional(readOnly = true)
    public LandAcquisitionResponse getById(Long id) {
        return toResponse(findAcquisition(id));
    }

    // UPDATE
    public LandAcquisitionResponse update(
            Long id,
            UpdateLandAcquisitionRequest request) {

        LandAcquisition acquisition = findAcquisition(id);

        String caseNumber = request.getCaseNumber().trim();

        if (repository.existsByCaseNumberAndIdNot(
                caseNumber, id)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Acquisition case number already exists"
            );
        }

        acquisition.setCaseNumber(caseNumber);

        acquisition.setProjectName(request.getProjectName().trim());
        acquisition.setState(request.getState().trim());
        acquisition.setDistrict(request.getDistrict().trim());
        acquisition.setVillage(request.getVillage().trim());
        acquisition.setKhasraNumber(request.getKhasraNumber());
        acquisition.setProposedArea(request.getProposedArea());
        acquisition.setAreaUnit(request.getAreaUnit().trim());
        acquisition.setLandOwnerName(request.getLandOwnerName().trim());
        acquisition.setAcquisitionType(request.getAcquisitionType());
        acquisition.setEstimatedCost(request.getEstimatedCost());
        acquisition.setApprovedCost(request.getApprovedCost());
        acquisition.setProposalDate(request.getProposalDate());
        acquisition.setApprovalDate(request.getApprovalDate());
        acquisition.setPossessionDate(request.getPossessionDate());
        acquisition.setRemarks(request.getRemarks());

        validateDates(acquisition);

        return toResponse(repository.save(acquisition));
    }

    // UPDATE STATUS
    public LandAcquisitionResponse updateStatus(
            Long id,
            UpdateLandAcquisitionStatusRequest request) {

        LandAcquisition acquisition = findAcquisition(id);

        String status = request.getStatus()
                .trim()
                .toUpperCase();

        if (!VALID_STATUSES.contains(status)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid acquisition status"
            );
        }

        acquisition.setStatus(status);

        return toResponse(repository.save(acquisition));
    }

    // FIND ACQUISITION
    private LandAcquisition findAcquisition(Long id) {
        return repository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Land acquisition record not found"
                        )
                );
    }

    // CREATE REQUEST MAPPING
    private void applyCreateRequest(
            LandAcquisition acquisition,
            CreateLandAcquisitionRequest request) {

        acquisition.setProjectName(request.getProjectName().trim());
        acquisition.setState(request.getState().trim());
        acquisition.setDistrict(request.getDistrict().trim());
        acquisition.setVillage(request.getVillage().trim());
        acquisition.setKhasraNumber(request.getKhasraNumber());
        acquisition.setProposedArea(request.getProposedArea());
        acquisition.setAreaUnit(request.getAreaUnit().trim());
        acquisition.setLandOwnerName(request.getLandOwnerName().trim());
        acquisition.setAcquisitionType(request.getAcquisitionType());
        acquisition.setEstimatedCost(request.getEstimatedCost());
        acquisition.setApprovedCost(request.getApprovedCost());
        acquisition.setProposalDate(request.getProposalDate());
        acquisition.setApprovalDate(request.getApprovalDate());
        acquisition.setPossessionDate(request.getPossessionDate());
        acquisition.setRemarks(request.getRemarks());
    }

    // DATE VALIDATION
    private void validateDates(LandAcquisition acquisition) {

        if (acquisition.getProposalDate() != null
                && acquisition.getApprovalDate() != null
                && acquisition.getApprovalDate()
                .isBefore(acquisition.getProposalDate())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Approval date cannot be before proposal date"
            );
        }

        if (acquisition.getApprovalDate() != null
                && acquisition.getPossessionDate() != null
                && acquisition.getPossessionDate()
                .isBefore(acquisition.getApprovalDate())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Possession date cannot be before approval date"
            );
        }

        if (acquisition.getApprovalDate() == null
                && acquisition.getProposalDate() != null
                && acquisition.getPossessionDate() != null
                && acquisition.getPossessionDate()
                .isBefore(acquisition.getProposalDate())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Possession date cannot be before proposal date"
            );
        }
    }

    // ENTITY TO RESPONSE DTO
    private LandAcquisitionResponse toResponse(
            LandAcquisition acquisition) {

        LandAcquisitionResponse response =
                new LandAcquisitionResponse();

        response.setId(acquisition.getId());
        response.setCaseNumber(acquisition.getCaseNumber());
        response.setProjectName(acquisition.getProjectName());
        response.setState(acquisition.getState());
        response.setDistrict(acquisition.getDistrict());
        response.setVillage(acquisition.getVillage());
        response.setKhasraNumber(acquisition.getKhasraNumber());
        response.setProposedArea(acquisition.getProposedArea());
        response.setAreaUnit(acquisition.getAreaUnit());
        response.setLandOwnerName(acquisition.getLandOwnerName());
        response.setAcquisitionType(acquisition.getAcquisitionType());
        response.setEstimatedCost(acquisition.getEstimatedCost());
        response.setApprovedCost(acquisition.getApprovedCost());
        response.setProposalDate(acquisition.getProposalDate());
        response.setApprovalDate(acquisition.getApprovalDate());
        response.setPossessionDate(acquisition.getPossessionDate());
        response.setStatus(acquisition.getStatus());
        response.setRemarks(acquisition.getRemarks());
        response.setCreatedAt(acquisition.getCreatedAt());
        response.setUpdatedAt(acquisition.getUpdatedAt());

        return response;
    }
}
