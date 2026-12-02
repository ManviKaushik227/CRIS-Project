package com.cris.land_management.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public class CreateLandAcquisitionRequest {

    @NotBlank
    private String caseNumber;

    @NotBlank
    private String projectName;

    @NotBlank
    private String state;

    @NotBlank
    private String district;

    @NotBlank
    private String village;

    private String khasraNumber;

    @NotNull
    @DecimalMin("0.001")
    private BigDecimal proposedArea;

    @NotBlank
    private String areaUnit;

    @NotBlank
    private String landOwnerName;

    private String acquisitionType;

    @DecimalMin("0.0")
    private BigDecimal estimatedCost;

    @DecimalMin("0.0")
    private BigDecimal approvedCost;

    private LocalDate proposalDate;

    private LocalDate approvalDate;

    private LocalDate possessionDate;

    private String remarks;

    public String getCaseNumber() { return caseNumber; }
    public void setCaseNumber(String caseNumber) { this.caseNumber = caseNumber; }

    public String getProjectName() { return projectName; }
    public void setProjectName(String projectName) { this.projectName = projectName; }

    public String getState() { return state; }
    public void setState(String state) { this.state = state; }

    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district; }

    public String getVillage() { return village; }
    public void setVillage(String village) { this.village = village; }

    public String getKhasraNumber() { return khasraNumber; }
    public void setKhasraNumber(String khasraNumber) { this.khasraNumber = khasraNumber; }

    public BigDecimal getProposedArea() { return proposedArea; }
    public void setProposedArea(BigDecimal proposedArea) { this.proposedArea = proposedArea; }

    public String getAreaUnit() { return areaUnit; }
    public void setAreaUnit(String areaUnit) { this.areaUnit = areaUnit; }

    public String getLandOwnerName() { return landOwnerName; }
    public void setLandOwnerName(String landOwnerName) { this.landOwnerName = landOwnerName; }

    public String getAcquisitionType() { return acquisitionType; }
    public void setAcquisitionType(String acquisitionType) { this.acquisitionType = acquisitionType; }

    public BigDecimal getEstimatedCost() { return estimatedCost; }
    public void setEstimatedCost(BigDecimal estimatedCost) { this.estimatedCost = estimatedCost; }

    public BigDecimal getApprovedCost() { return approvedCost; }
    public void setApprovedCost(BigDecimal approvedCost) { this.approvedCost = approvedCost; }

    public LocalDate getProposalDate() { return proposalDate; }
    public void setProposalDate(LocalDate proposalDate) { this.proposalDate = proposalDate; }

    public LocalDate getApprovalDate() { return approvalDate; }
    public void setApprovalDate(LocalDate approvalDate) { this.approvalDate = approvalDate; }

    public LocalDate getPossessionDate() { return possessionDate; }
    public void setPossessionDate(LocalDate possessionDate) { this.possessionDate = possessionDate; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
}