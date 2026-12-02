package com.cris.land_management.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record WayleaveStatusRequest(
        @NotBlank
        @Pattern(regexp = "APPLIED|UNDER_REVIEW|APPROVED|ACTIVE|REJECTED|EXPIRED|TERMINATED",
                message = "invalid status")
        String status,
        @Size(max = 1000) String remarks
) {}