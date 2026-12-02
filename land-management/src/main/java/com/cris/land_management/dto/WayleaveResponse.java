package com.cris.land_management.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record WayleaveResponse(
        Long id,
        String wayleaveNumber,
        Long landAssetId,
        String landAssetCode,
        String applicantName,
        String applicantType,
        String wayleaveType,
        String purposeDescription,
        BigDecimal affectedArea,
        String areaUnit,
        BigDecimal lengthInMeters,
        LocalDate applicationDate,
        LocalDate approvalDate,
        LocalDate startDate,
        LocalDate expiryDate,
        BigDecimal annualFee,
        String status,
        String remarks,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}