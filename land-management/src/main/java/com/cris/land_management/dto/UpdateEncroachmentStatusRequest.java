
package com.cris.land_management.dto;

import jakarta.validation.constraints.NotBlank;

public class UpdateEncroachmentStatusRequest {

    @NotBlank
    private String status;

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
