package com.cris.land_management.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public record WayleaveRequest(
        @NotBlank @Size(max = 100) String wayleaveNumber,
        @NotNull Long landAssetId,
        @NotBlank String applicantName,
        String applicantType,
        @NotBlank
        @Pattern(regexp = "PIPELINE|CABLE|POWER_LINE|ROAD_CROSSING|OTHER",
                message = "must be PIPELINE, CABLE, POWER_LINE, ROAD_CROSSING or OTHER")
        String wayleaveType,
        @Size(max = 1000) String purposeDescription,
        @DecimalMin("0.0") BigDecimal affectedArea,
        String areaUnit,
        @DecimalMin("0.0") BigDecimal lengthInMeters,
        LocalDate applicationDate,
        LocalDate approvalDate,
        LocalDate startDate,
        LocalDate expiryDate,
        @DecimalMin("0.0") BigDecimal annualFee,
        @NotBlank
        @Pattern(regexp = "APPLIED|UNDER_REVIEW|APPROVED|ACTIVE|REJECTED|EXPIRED|TERMINATED",
                message = "invalid status")
        String status,
        @Size(max = 1000) String remarks
) {}