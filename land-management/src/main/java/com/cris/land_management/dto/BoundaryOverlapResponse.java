package com.cris.land_management.dto;

/** One other parcel whose current boundary overlaps the boundary that was asked about. */
public record BoundaryOverlapResponse(
        Long boundaryId,
        Long landAssetId,
        String assetCode,
        Double overlapSqm,
        Double overlapHectares) {
}
