
package com.cris.land_management.dto;

import com.cris.land_management.entity.VacantLand;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class VacantLandResponse {

    private Long id;
    private Long landAssetId;
    private String assetCode;
    private BigDecimal availableArea;
    private String areaUnit;
    private LocalDate lastInspectionDate;
    private String proposedUse;
    private String status;
    private String remarks;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public VacantLandResponse(VacantLand vacantLand) {
        this.id = vacantLand.getId();
        this.landAssetId = vacantLand.getLandAsset().getId();
        this.assetCode = vacantLand.getLandAsset().getAssetCode();
        this.availableArea = vacantLand.getAvailableArea();
        this.areaUnit = vacantLand.getAreaUnit();
        this.lastInspectionDate = vacantLand.getLastInspectionDate();
        this.proposedUse = vacantLand.getProposedUse();
        this.status = vacantLand.getStatus();
        this.remarks = vacantLand.getRemarks();
        this.createdAt = vacantLand.getCreatedAt();
        this.updatedAt = vacantLand.getUpdatedAt();
    }

    public Long getId() { return id; }
    public Long getLandAssetId() { return landAssetId; }
    public String getAssetCode() { return assetCode; }
    public BigDecimal getAvailableArea() { return availableArea; }
    public String getAreaUnit() { return areaUnit; }
    public LocalDate getLastInspectionDate() { return lastInspectionDate; }
    public String getProposedUse() { return proposedUse; }
    public String getStatus() { return status; }
    public String getRemarks() { return remarks; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
