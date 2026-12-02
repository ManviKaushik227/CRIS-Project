
package com.cris.land_management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "vacant_lands")
public class VacantLand {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "land_asset_id", nullable = false, unique = true)
    private LandAsset landAsset;

    @Column(nullable = false, precision = 15, scale = 3)
    private BigDecimal availableArea;

    @Column(nullable = false, length = 30)
    private String areaUnit;

    private LocalDate lastInspectionDate;

    @Column(length = 1000)
    private String proposedUse;

    @Column(nullable = false, length = 30)
    private String status = "AVAILABLE";

    @Column(length = 2000)
    private String remarks;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
        if (status == null) {
            status = "AVAILABLE";
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public LandAsset getLandAsset() { return landAsset; }
    public void setLandAsset(LandAsset landAsset) { this.landAsset = landAsset; }

    public BigDecimal getAvailableArea() { return availableArea; }
    public void setAvailableArea(BigDecimal availableArea) { this.availableArea = availableArea; }

    public String getAreaUnit() { return areaUnit; }
    public void setAreaUnit(String areaUnit) { this.areaUnit = areaUnit; }

    public LocalDate getLastInspectionDate() { return lastInspectionDate; }
    public void setLastInspectionDate(LocalDate lastInspectionDate) { this.lastInspectionDate = lastInspectionDate; }

    public String getProposedUse() { return proposedUse; }
    public void setProposedUse(String proposedUse) { this.proposedUse = proposedUse; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
