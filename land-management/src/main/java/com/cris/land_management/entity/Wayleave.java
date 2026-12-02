package com.cris.land_management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "wayleaves")
public class Wayleave {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String wayleaveNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "land_asset_id", nullable = false)
    private LandAsset landAsset;

    @Column(nullable = false)
    private String applicantName;
    private String applicantType;

    @Column(nullable = false, length = 30)
    private String wayleaveType;

    @Column(length = 1000)
    private String purposeDescription;

    @Column(precision = 18, scale = 4)
    private BigDecimal affectedArea;
    private String areaUnit;

    @Column(precision = 18, scale = 2)
    private BigDecimal lengthInMeters;

    private LocalDate applicationDate;
    private LocalDate approvalDate;
    private LocalDate startDate;
    private LocalDate expiryDate;

    @Column(precision = 15, scale = 2)
    private BigDecimal annualFee;

    @Column(nullable = false, length = 30)
    private String status;

    @Column(length = 1000)
    private String remarks;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() { createdAt = LocalDateTime.now(); updatedAt = createdAt; }

    @PreUpdate
    void onUpdate() { updatedAt = LocalDateTime.now(); }

    public Long getId() { return id; }
    public String getWayleaveNumber() { return wayleaveNumber; }
    public void setWayleaveNumber(String v) { this.wayleaveNumber = v; }
    public LandAsset getLandAsset() { return landAsset; }
    public void setLandAsset(LandAsset v) { this.landAsset = v; }
    public String getApplicantName() { return applicantName; }
    public void setApplicantName(String v) { this.applicantName = v; }
    public String getApplicantType() { return applicantType; }
    public void setApplicantType(String v) { this.applicantType = v; }
    public String getWayleaveType() { return wayleaveType; }
    public void setWayleaveType(String v) { this.wayleaveType = v; }
    public String getPurposeDescription() { return purposeDescription; }
    public void setPurposeDescription(String v) { this.purposeDescription = v; }
    public BigDecimal getAffectedArea() { return affectedArea; }
    public void setAffectedArea(BigDecimal v) { this.affectedArea = v; }
    public String getAreaUnit() { return areaUnit; }
    public void setAreaUnit(String v) { this.areaUnit = v; }
    public BigDecimal getLengthInMeters() { return lengthInMeters; }
    public void setLengthInMeters(BigDecimal v) { this.lengthInMeters = v; }
    public LocalDate getApplicationDate() { return applicationDate; }
    public void setApplicationDate(LocalDate v) { this.applicationDate = v; }
    public LocalDate getApprovalDate() { return approvalDate; }
    public void setApprovalDate(LocalDate v) { this.approvalDate = v; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate v) { this.startDate = v; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public void setExpiryDate(LocalDate v) { this.expiryDate = v; }
    public BigDecimal getAnnualFee() { return annualFee; }
    public void setAnnualFee(BigDecimal v) { this.annualFee = v; }
    public String getStatus() { return status; }
    public void setStatus(String v) { this.status = v; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String v) { this.remarks = v; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}