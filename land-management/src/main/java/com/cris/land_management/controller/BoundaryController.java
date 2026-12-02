package com.cris.land_management.controller;

import com.cris.land_management.dto.BoundaryOverlapResponse;
import com.cris.land_management.dto.BoundaryResponse;
import com.cris.land_management.service.BoundaryService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Boundaries of land assets.
 *
 * Boundaries are sent and returned as GeoJSON Features, the format Leaflet and most GIS tools use:
 * {
 *   "type": "Feature",
 *   "properties": { "landAssetId": 1, "surveyDate": "2026-11-19", "source": "SURVEY", "remarks": "..." },
 *   "geometry": { "type": "Polygon", "coordinates": [ [ [lon, lat], ... ] ] }
 * }
 * Use "assetCode" instead of "landAssetId" in properties if you prefer.
 */
@RestController
@RequestMapping("/api/boundaries")
public class BoundaryController {

    private static final String GEO_JSON = "application/geo+json";
    private static final MediaType GEO_JSON_TYPE = MediaType.parseMediaType(GEO_JSON);

    private final BoundaryService service;

    public BoundaryController(BoundaryService service) {
        this.service = service;
    }

    /** Boundary versions without polygons. Filter with landAssetId and currentOnly. */
    @GetMapping
    public List<BoundaryResponse> list(
            @RequestParam(name = "landAssetId", required = false) Long landAssetId,
            @RequestParam(name = "currentOnly", defaultValue = "false") boolean currentOnly) {
        return service.list(landAssetId, currentOnly);
    }

    /** One boundary as a GeoJSON Feature. */
    @GetMapping(value = "/{id}", produces = {GEO_JSON, MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<String> get(@PathVariable("id") long id) {
        return ResponseEntity.ok().contentType(GEO_JSON_TYPE).body(service.get(id));
    }

    /**
     * Adds a boundary. It becomes the next version of the asset and the current boundary.
     * Add rejectOverlap=true to refuse a boundary that overlaps another parcel.
     * For a bare geometry body, pass landAssetId as a parameter.
     */
    @PostMapping(consumes = {MediaType.APPLICATION_JSON_VALUE, GEO_JSON},
            produces = {GEO_JSON, MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<String> create(
            @RequestBody String body,
            @RequestParam(name = "landAssetId", required = false) Long landAssetId,
            @RequestParam(name = "rejectOverlap", defaultValue = "false") boolean rejectOverlap,
            Authentication authentication) {
        String feature = service.create(body, landAssetId, rejectOverlap, username(authentication));
        return ResponseEntity.status(201).contentType(GEO_JSON_TYPE).body(feature);
    }

    /** Corrects a boundary in place. Fields left out stay as they are. */
    @PutMapping(value = "/{id}", consumes = {MediaType.APPLICATION_JSON_VALUE, GEO_JSON},
            produces = {GEO_JSON, MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<String> update(
            @PathVariable("id") long id,
            @RequestBody String body,
            @RequestParam(name = "rejectOverlap", defaultValue = "false") boolean rejectOverlap) {
        return ResponseEntity.ok().contentType(GEO_JSON_TYPE).body(service.update(id, body, rejectOverlap));
    }

    /** Makes an older version the current boundary of its asset again. */
    @PostMapping("/{id}/make-current")
    public BoundaryResponse makeCurrent(@PathVariable("id") long id) {
        return service.makeCurrent(id);
    }

    /** Parcels whose current boundary overlaps this one. */
    @GetMapping("/{id}/overlaps")
    public List<BoundaryOverlapResponse> overlaps(@PathVariable("id") long id) {
        return service.overlaps(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    private static String username(Authentication authentication) {
        return authentication == null || authentication.getName() == null ? "unknown" : authentication.getName();
    }
}
