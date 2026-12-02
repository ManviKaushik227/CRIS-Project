
package com.cris.land_management.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public class CreateEncroachmentRequest {

    @NotBlank
    private String caseNumber;

    @NotNull
    private Long landAssetId;

    @NotNull
    private LocalDate detectionDate;

    @NotBlank
    private String encroacherName;

    private String encroacherType;

    @NotNull
    @DecimalMin(value = "0.001")
    private BigDecimal occupiedArea;

    @NotBlank
    private String areaUnit;

    private String description;
    private String locationDetails;
    private String noticeReference;
    private LocalDate noticeDate;
    private String legalCaseReference;
    private String remarks;

    public String getCaseNumber() {
        return caseNumber;
    }

    public void setCaseNumber(String caseNumber) {
        this.caseNumber = caseNumber;
    }

    public Long getLandAssetId() {
        return landAssetId;
    }

    public void setLandAssetId(Long landAssetId) {
        this.landAssetId = landAssetId;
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

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }
}
