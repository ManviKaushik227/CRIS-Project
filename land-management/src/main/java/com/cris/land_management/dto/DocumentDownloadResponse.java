
package com.cris.land_management.dto;

import org.springframework.core.io.Resource;

public record DocumentDownloadResponse(
        Resource resource,
        String contentType,
        String originalFileName
) {}
