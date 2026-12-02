package com.cris.land_management.dto;

import java.util.List;

/** What happened to each feature in an imported GeoJSON file. */
public record BoundaryImportResult(
        int total,
        int imported,
        int failed,
        List<Item> items) {

    /**
     * @param index   position of the feature in the file, starting at 1
     * @param status  IMPORTED or FAILED
     * @param message the reason, when the feature failed
     */
    public record Item(
            int index,
            String status,
            Long boundaryId,
            String assetCode,
            Integer versionNo,
            Integer overlapCount,
            String message) {
    }
}
