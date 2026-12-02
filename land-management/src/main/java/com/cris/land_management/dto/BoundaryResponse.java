package com.cris.land_management.dto;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Details of one boundary version, without the polygon itself.
 * The same values are used as the "properties" of the GeoJSON feature for that boundary.
 */
public record BoundaryResponse(
        Long boundaryId,
        Long landAssetId,
        String assetCode,
        Integer versionNo,
        Boolean current,
        String geometryType,
        Double areaSqm,
        Double areaHectares,
        Double areaAcres,
        Double perimeterM,
        Double recordedArea,
        String recordedAreaUnit,
        Double areaDifferencePercent,
        String surveyDate,
        String source,
        String remarks,
        String createdBy,
        String createdAt,
        String updatedAt,
        Double centerLon,
        Double centerLat,
        List<Double> bbox) {

    /** The attributes of the GeoJSON feature. The bounding box goes on the feature itself. */
    public Map<String, Object> toProperties() {
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("boundaryId", boundaryId);
        p.put("landAssetId", landAssetId);
        p.put("assetCode", assetCode);
        p.put("versionNo", versionNo);
        p.put("current", current);
        p.put("geometryType", geometryType);
        p.put("areaSqm", areaSqm);
        p.put("areaHectares", areaHectares);
        p.put("areaAcres", areaAcres);
        p.put("perimeterM", perimeterM);
        p.put("recordedArea", recordedArea);
        p.put("recordedAreaUnit", recordedAreaUnit);
        p.put("areaDifferencePercent", areaDifferencePercent);
        p.put("surveyDate", surveyDate);
        p.put("source", source);
        p.put("remarks", remarks);
        p.put("createdBy", createdBy);
        p.put("createdAt", createdAt);
        p.put("updatedAt", updatedAt);
        p.put("centerLon", centerLon);
        p.put("centerLat", centerLat);
        return p;
    }
}
