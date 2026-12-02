package com.cris.land_management.dto;

import java.time.LocalDateTime;

public class DocumentResponse {

    private Long id;
    private String documentName;
    private String documentType;
    private String originalFileName;
    private String contentType;
    private Long fileSize;

    private Long landAssetId;
    private Long landAcquisitionId;
    private Long encroachmentId;
    private Long wayleaveId;

    private String uploadedBy;
    private LocalDateTime uploadedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getDocumentName() {
        return documentName;
    }

    public void setDocumentName(String documentName) {
        this.documentName = documentName;
    }

    public String getDocumentType() {
        return documentType;
    }

    public void setDocumentType(String documentType) {
        this.documentType = documentType;
    }

    public String getOriginalFileName() {
        return originalFileName;
    }

    public void setOriginalFileName(String originalFileName) {
        this.originalFileName = originalFileName;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public Long getFileSize() {
        return fileSize;
    }

    public void setFileSize(Long fileSize) {
        this.fileSize = fileSize;
    }

    public Long getLandAssetId() {
        return landAssetId;
    }

    public void setLandAssetId(Long landAssetId) {
        this.landAssetId = landAssetId;
    }

    public Long getLandAcquisitionId() {
        return landAcquisitionId;
    }

    public void setLandAcquisitionId(Long landAcquisitionId) {
        this.landAcquisitionId = landAcquisitionId;
    }

    public Long getEncroachmentId() {
        return encroachmentId;
    }

    public void setEncroachmentId(Long encroachmentId) {
        this.encroachmentId = encroachmentId;
    }

    public Long getWayleaveId() {
        return wayleaveId;
    }

    public void setWayleaveId(Long wayleaveId) {
        this.wayleaveId = wayleaveId;
    }

    public String getUploadedBy() {
        return uploadedBy;
    }

    public void setUploadedBy(String uploadedBy) {
        this.uploadedBy = uploadedBy;
    }

    public LocalDateTime getUploadedAt() {
        return uploadedAt;
    }

    public void setUploadedAt(LocalDateTime uploadedAt) {
        this.uploadedAt = uploadedAt;
    }
}