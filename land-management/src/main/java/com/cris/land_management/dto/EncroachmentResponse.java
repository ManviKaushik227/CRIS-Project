
package com.cris.land_management.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class EncroachmentResponse {

    private Long id;
    private String caseNumber;
    private Long landAssetId;
    private String assetCode;
    private LocalDate detectionDate;
    private String encroacherName;
    private String encroacherType;
    private BigDecimal occupiedArea;
    private String areaUnit;
    private String description;
    private String locationDetails;
    private String noticeReference;
    private LocalDate noticeDate;
    private String legalCaseReference;
    private String status;
    private String remarks;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public EncroachmentResponse(
            Long id,
            String caseNumber,
            Long landAssetId,
            String assetCode,
            LocalDate detectionDate,
            String encroacherName,
            String encroacherType,
            BigDecimal occupiedArea,
            String areaUnit,
            String description,
            String locationDetails,
            String noticeReference,
            LocalDate noticeDate,
            String legalCaseReference,
            String status,
            String remarks,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {

        this.id = id;
        this.caseNumber = caseNumber;
        this.landAssetId = landAssetId;
        this.assetCode = assetCode;
        this.detectionDate = detectionDate;
        this.encroacherName = encroacherName;
        this.encroacherType = encroacherType;
        this.occupiedArea = occupiedArea;
        this.areaUnit = areaUnit;
        this.description = description;
        this.locationDetails = locationDetails;
        this.noticeReference = noticeReference;
        this.noticeDate = noticeDate;
        this.legalCaseReference = legalCaseReference;
        this.status = status;
        this.remarks = remarks;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() { return id; }
    public String getCaseNumber() { return caseNumber; }
    public Long getLandAssetId() { return landAssetId; }
    public String getAssetCode() { return assetCode; }
    public LocalDate getDetectionDate() { return detectionDate; }
    public String getEncroacherName() { return encroacherName; }
    public String getEncroacherType() { return encroacherType; }
    public BigDecimal getOccupiedArea() { return occupiedArea; }
    public String getAreaUnit() { return areaUnit; }
    public String getDescription() { return description; }
    public String getLocationDetails() { return locationDetails; }
    public String getNoticeReference() { return noticeReference; }
    public LocalDate getNoticeDate() { return noticeDate; }
    public String getLegalCaseReference() { return legalCaseReference; }
    public String getStatus() { return status; }
    public String getRemarks() { return remarks; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
