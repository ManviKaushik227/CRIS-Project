
package com.cris.land_management.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public class CreateVacantLandRequest {

    @NotNull
    private Long landAssetId;

    @NotNull
    @DecimalMin("0.001")
    private BigDecimal availableArea;

    @NotBlank
    private String areaUnit;

    private LocalDate lastInspectionDate;
    private String proposedUse;
    private String remarks;

    public Long getLandAssetId() { return landAssetId; }
    public void setLandAssetId(Long landAssetId) { this.landAssetId = landAssetId; }

    public BigDecimal getAvailableArea() { return availableArea; }
    public void setAvailableArea(BigDecimal availableArea) { this.availableArea = availableArea; }

    public String getAreaUnit() { return areaUnit; }
    public void setAreaUnit(String areaUnit) { this.areaUnit = areaUnit; }

    public LocalDate getLastInspectionDate() { return lastInspectionDate; }
    public void setLastInspectionDate(LocalDate lastInspectionDate) { this.lastInspectionDate = lastInspectionDate; }

    public String getProposedUse() { return proposedUse; }
    public void setProposedUse(String proposedUse) { this.proposedUse = proposedUse; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
}
