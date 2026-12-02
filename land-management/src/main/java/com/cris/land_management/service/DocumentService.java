package com.cris.land_management.service;

import com.cris.land_management.dto.DocumentDownloadResponse;
import com.cris.land_management.dto.DocumentResponse;
import com.cris.land_management.entity.*;
import com.cris.land_management.repository.*;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.Locale;

@Service
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final LandAssetRepository landAssetRepository;
    private final LandAcquisitionRepository landAcquisitionRepository;
    private final EncroachmentRepository encroachmentRepository;
    private final UserRepository userRepository;
    private final DocumentStorageService storageService;
    private final WayleaveRepository wayleaveRepository;

    public DocumentService(
            DocumentRepository documentRepository,
            LandAssetRepository landAssetRepository,
            LandAcquisitionRepository landAcquisitionRepository,
            EncroachmentRepository encroachmentRepository,
            UserRepository userRepository,
            DocumentStorageService storageService,
            WayleaveRepository wayleaveRepository) {

        this.documentRepository = documentRepository;
        this.landAssetRepository = landAssetRepository;
        this.landAcquisitionRepository = landAcquisitionRepository;
        this.encroachmentRepository = encroachmentRepository;
        this.userRepository = userRepository;
        this.storageService = storageService;
        this.wayleaveRepository = wayleaveRepository;
    }

    @Transactional
    public DocumentResponse upload(
            MultipartFile file,
            String documentName,
            String documentType,
            Long landAssetId,
            Long landAcquisitionId,
            Long encroachmentId,
            Long wayleaveId,
            String username) {

        if (documentName == null || documentName.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Document name is required");
        }

        if (documentName.trim().length() > 200) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Document name cannot exceed 200 characters");
        }

        if (documentType == null || documentType.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Document type is required");
        }

        if (documentType.trim().length() > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Document type cannot exceed 100 characters");
        }

        Document document = new Document();

        document.setDocumentName(documentName.trim());
        document.setDocumentType(documentType.trim());

        if (landAssetId != null) {
            LandAsset asset = landAssetRepository.findById(landAssetId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Land asset not found"));

            document.setLandAsset(asset);
        }

        if (landAcquisitionId != null) {
            LandAcquisition acquisition =
                    landAcquisitionRepository.findById(landAcquisitionId)
                            .orElseThrow(() -> new ResponseStatusException(
                                    HttpStatus.NOT_FOUND,
                                    "Land acquisition not found"));

            document.setLandAcquisition(acquisition);
        }

        if (encroachmentId != null) {
            Encroachment encroachment =
                    encroachmentRepository.findById(encroachmentId)
                            .orElseThrow(() -> new ResponseStatusException(
                                    HttpStatus.NOT_FOUND,
                                    "Encroachment not found"));

            document.setEncroachment(encroachment);
        }

        if (wayleaveId != null) {
            Wayleave wayleave = wayleaveRepository.findById(wayleaveId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Wayleave not found"));

            document.setWayleave(wayleave);
        }

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Uploading user not found"));

        document.setUploadedBy(user);

        DocumentStorageService.StoredFile storedFile =
                storageService.store(file);

        document.setOriginalFileName(storedFile.originalFileName());
        document.setStoredFileName(storedFile.storedFileName());
        document.setFilePath(storedFile.filePath());
        document.setContentType(storedFile.contentType());
        document.setFileSize(storedFile.fileSize());

        try {
            Document savedDocument = documentRepository.save(document);
            return toResponse(savedDocument);

        } catch (RuntimeException e) {
            storageService.delete(storedFile.storedFileName());
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> getAll(
            String documentType,
            Long landAssetId,
            Long landAcquisitionId,
            Long encroachmentId,
            Long wayleaveId) {

        Specification<Document> specification = (root, query, criteriaBuilder) -> {

            List<Predicate> predicates = new ArrayList<>();

            if (documentType != null && !documentType.isBlank()) {
                predicates.add(
                        criteriaBuilder.equal(
                                criteriaBuilder.lower(root.get("documentType")),
                                documentType.trim().toLowerCase(Locale.ROOT)
                        )
                );
            }

            if (landAssetId != null) {
                predicates.add(
                        criteriaBuilder.equal(
                                root.get("landAsset").get("id"),
                                landAssetId
                        )
                );
            }

            if (landAcquisitionId != null) {
                predicates.add(
                        criteriaBuilder.equal(
                                root.get("landAcquisition").get("id"),
                                landAcquisitionId
                        )
                );
            }

            if (encroachmentId != null) {
                predicates.add(
                        criteriaBuilder.equal(
                                root.get("encroachment").get("id"),
                                encroachmentId
                        )
                );
            }

            if (wayleaveId != null) {
                predicates.add(
                        criteriaBuilder.equal(
                                root.get("wayleave").get("id"),
                                wayleaveId
                        )
                );
            }

            return criteriaBuilder.and(
                    predicates.toArray(new Predicate[0])
            );
        };

        return documentRepository.findAll(
                        specification,
                        Sort.by(Sort.Direction.DESC, "uploadedAt")
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public DocumentResponse getById(Long id) {
        return toResponse(findDocument(id));
    }

    @Transactional(readOnly = true)
    public DocumentDownloadResponse download(Long id) {

        Document document = findDocument(id);

        Resource resource =
                storageService.load(document.getStoredFileName());

        return new DocumentDownloadResponse(
                resource,
                document.getContentType(),
                document.getOriginalFileName()
        );
    }

    @Transactional
    public void delete(Long id) {

        Document document = findDocument(id);

        documentRepository.delete(document);

        storageService.delete(document.getStoredFileName());
    }

    private Document findDocument(Long id) {

        return documentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Document not found"));
    }

    private DocumentResponse toResponse(Document document) {

        DocumentResponse response = new DocumentResponse();

        response.setId(document.getId());
        response.setDocumentName(document.getDocumentName());
        response.setDocumentType(document.getDocumentType());
        response.setOriginalFileName(document.getOriginalFileName());
        response.setContentType(document.getContentType());
        response.setFileSize(document.getFileSize());

        if (document.getLandAsset() != null) {
            response.setLandAssetId(document.getLandAsset().getId());
        }

        if (document.getLandAcquisition() != null) {
            response.setLandAcquisitionId(
                    document.getLandAcquisition().getId());
        }

        if (document.getEncroachment() != null) {
            response.setEncroachmentId(
                    document.getEncroachment().getId());
        }

        if (document.getWayleave() != null) {
            response.setWayleaveId(document.getWayleave().getId());
        }

        if (document.getUploadedBy() != null) {
            response.setUploadedBy(
                    document.getUploadedBy().getUsername());
        }

        response.setUploadedAt(document.getUploadedAt());

        return response;
    }
}