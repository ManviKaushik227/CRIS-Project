package com.cris.land_management.dto;

import jakarta.validation.constraints.NotBlank;

public class UpdateLandAcquisitionStatusRequest {

    @NotBlank
    private String status;

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}