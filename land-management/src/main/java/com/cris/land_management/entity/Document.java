package com.cris.land_management.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "documents")
public class Document {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String documentName;

    @Column(nullable = false, length = 100)
    private String documentType;

    @Column(nullable = false)
    private String originalFileName;

    @Column(nullable = false, unique = true)
    private String storedFileName;

    @Column(nullable = false)
    private String filePath;

    private String contentType;

    private Long fileSize;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "land_asset_id")
    private LandAsset landAsset;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "land_acquisition_id")
    private LandAcquisition landAcquisition;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "encroachment_id")
    private Encroachment encroachment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "wayleave_id")
    private Wayleave wayleave;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "uploaded_by")
    private User uploadedBy;

    private LocalDateTime uploadedAt;

    @PrePersist
    protected void onCreate() {
        if (uploadedAt == null) {
            uploadedAt = LocalDateTime.now();
        }
    }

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

    public String getStoredFileName() {
        return storedFileName;
    }

    public void setStoredFileName(String storedFileName) {
        this.storedFileName = storedFileName;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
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

    public LandAsset getLandAsset() {
        return landAsset;
    }

    public void setLandAsset(LandAsset landAsset) {
        this.landAsset = landAsset;
    }

    public LandAcquisition getLandAcquisition() {
        return landAcquisition;
    }

    public void setLandAcquisition(LandAcquisition landAcquisition) {
        this.landAcquisition = landAcquisition;
    }

    public Encroachment getEncroachment() {
        return encroachment;
    }

    public void setEncroachment(Encroachment encroachment) {
        this.encroachment = encroachment;
    }

    public Wayleave getWayleave() {
        return wayleave;
    }

    public void setWayleave(Wayleave wayleave) {
        this.wayleave = wayleave;
    }

    public User getUploadedBy() {
        return uploadedBy;
    }

    public void setUploadedBy(User uploadedBy) {
        this.uploadedBy = uploadedBy;
    }

    public LocalDateTime getUploadedAt() {
        return uploadedAt;
    }

    public void setUploadedAt(LocalDateTime uploadedAt) {
        this.uploadedAt = uploadedAt;
    }
}