
package com.cris.land_management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "encroachments")
public class Encroachment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String caseNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "land_asset_id", nullable = false)
    private LandAsset landAsset;

    @Column(nullable = false)
    private LocalDate detectionDate;

    @Column(nullable = false)
    private String encroacherName;

    private String encroacherType;

    @Column(nullable = false, precision = 15, scale = 3)
    private BigDecimal occupiedArea;

    @Column(nullable = false)
    private String areaUnit;

    @Column(length = 2000)
    private String description;

    @Column(length = 1000)
    private String locationDetails;

    private String noticeReference;

    private LocalDate noticeDate;

    private String legalCaseReference;

    @Column(nullable = false)
    private String status;

    @Column(length = 2000)
    private String remarks;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();

        if (status == null) {
            status = "DETECTED";
        }
    }

    @PreUpdate
    public void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCaseNumber() {
        return caseNumber;
    }

    public void setCaseNumber(String caseNumber) {
        this.caseNumber = caseNumber;
    }

    public LandAsset getLandAsset() {
        return landAsset;
    }

    public void setLandAsset(LandAsset landAsset) {
        this.landAsset = landAsset;
    }

    public LocalDate getDetectionDate() {
        return detectionDate;
    }

    public void setDetectionDate(LocalDate detectionDate) {
        this.detectionDate = detectionDate;
    }

    public String getEncroacherName() {
        return encroacherName;
    }

    public void setEncroacherName(String encroacherName) {
        this.encroacherName = encroacherName;
    }

    public String getEncroacherType() {
        return encroacherType;
    }

    public void setEncroacherType(String encroacherType) {
        this.encroacherType = encroacherType;
    }

    public BigDecimal getOccupiedArea() {
        return occupiedArea;
    }

    public void setOccupiedArea(BigDecimal occupiedArea) {
        this.occupiedArea = occupiedArea;
    }

    public String getAreaUnit() {
        return areaUnit;
    }

    public void setAreaUnit(String areaUnit) {
        this.areaUnit = areaUnit;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getLocationDetails() {
        return locationDetails;
    }

    public void setLocationDetails(String locationDetails) {
        this.locationDetails = locationDetails;
    }

    public String getNoticeReference() {
        return noticeReference;
    }

    public void setNoticeReference(String noticeReference) {
        this.noticeReference = noticeReference;
    }

    public LocalDate getNoticeDate() {
        return noticeDate;
    }

    public void setNoticeDate(LocalDate noticeDate) {
        this.noticeDate = noticeDate;
    }

    public String getLegalCaseReference() {
        return legalCaseReference;
    }

    public void setLegalCaseReference(String legalCaseReference) {
        this.legalCaseReference = legalCaseReference;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
