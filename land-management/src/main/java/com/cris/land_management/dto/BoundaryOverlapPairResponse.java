package com.cris.land_management.dto;

/** Two parcels whose current boundaries overlap each other. */
public record BoundaryOverlapPairResponse(
        Long firstBoundaryId,
        Long firstLandAssetId,
        String firstAssetCode,
        Long secondBoundaryId,
        Long secondLandAssetId,
        String secondAssetCode,
        Double overlapSqm,
        Double overlapHectares) {
}
