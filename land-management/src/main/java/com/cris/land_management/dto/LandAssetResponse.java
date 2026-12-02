
package com.cris.land_management.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class LandAssetResponse {

    private Long id;
    private String assetCode;
    private String plotNumber;
    private String zone;
    private String division;
    private String station;
    private String khasraNumber;
    private String surveyNumber;
    private String state;
    private String district;
    private String village;
    private BigDecimal area;
    private String areaUnit;
    private String ownershipType;
    private LocalDate acquisitionDate;
    private String landCategory;
    private String landUse;
    private String status;
    private String remarks;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public LandAssetResponse(
            Long id, String assetCode, String plotNumber,
            String zone, String division, String station,
            String khasraNumber, String surveyNumber,
            String state, String district, String village,
            BigDecimal area, String areaUnit,
            String ownershipType, LocalDate acquisitionDate,
            String landCategory, String landUse, String status,
            String remarks, LocalDateTime createdAt,
            LocalDateTime updatedAt) {

        this.id = id;
        this.assetCode = assetCode;
        this.plotNumber = plotNumber;
        this.zone = zone;
        this.division = division;
        this.station = station;
        this.khasraNumber = khasraNumber;
        this.surveyNumber = surveyNumber;
        this.state = state;
        this.district = district;
        this.village = village;
        this.area = area;
        this.areaUnit = areaUnit;
        this.ownershipType = ownershipType;
        this.acquisitionDate = acquisitionDate;
        this.landCategory = landCategory;
        this.landUse = landUse;
        this.status = status;
        this.remarks = remarks;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() { return id; }
    public String getAssetCode() { return assetCode; }
    public String getPlotNumber() { return plotNumber; }
    public String getZone() { return zone; }
    public String getDivision() { return division; }
    public String getStation() { return station; }
    public String getKhasraNumber() { return khasraNumber; }
    public String getSurveyNumber() { return surveyNumber; }
    public String getState() { return state; }
    public String getDistrict() { return district; }
    public String getVillage() { return village; }
    public BigDecimal getArea() { return area; }
    public String getAreaUnit() { return areaUnit; }
    public String getOwnershipType() { return ownershipType; }
    public LocalDate getAcquisitionDate() { return acquisitionDate; }
    public String getLandCategory() { return landCategory; }
    public String getLandUse() { return landUse; }
    public String getStatus() { return status; }
    public String getRemarks() { return remarks; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
