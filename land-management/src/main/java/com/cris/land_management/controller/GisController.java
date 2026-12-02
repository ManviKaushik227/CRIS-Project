package com.cris.land_management.controller;

import com.cris.land_management.dto.BoundaryImportResult;
import com.cris.land_management.dto.BoundaryOverlapPairResponse;
import com.cris.land_management.repository.BoundaryGeoRepository;
import com.cris.land_management.service.AssetLookup;
import com.cris.land_management.service.BoundaryService;
import com.cris.land_management.service.GisImportService;
import com.cris.land_management.service.GisLayerService;
import com.cris.land_management.service.GisSchemaInitializer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Map layers, GeoJSON import and export, overlap report and GIS status. */
@RestController
@RequestMapping("/api/gis")
public class GisController {

    private static final String GEO_JSON = "application/geo+json";
    private static final MediaType GEO_JSON_TYPE = MediaType.parseMediaType(GEO_JSON);

    private final GisLayerService layers;
    private final GisImportService importer;
    private final BoundaryService boundaries;
    private final AssetLookup assets;
    private final GisSchemaInitializer schema;
    private final BoundaryGeoRepository repo;

    public GisController(GisLayerService layers, GisImportService importer, BoundaryService boundaries,
                         AssetLookup assets, GisSchemaInitializer schema, BoundaryGeoRepository repo) {
        this.layers = layers;
        this.importer = importer;
        this.boundaries = boundaries;
        this.assets = assets;
        this.schema = schema;
        this.repo = repo;
    }

    /** Is PostGIS set up? Use this first when checking the module. */
    @GetMapping("/status")
    public Map<String, Object> status() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ready", schema.isReady());
        if (schema.isReady()) {
            m.put("postgis", repo.postgisVersion());
        } else {
            m.put("problem", schema.getProblem());
        }
        return m;
    }

    /** Counts for a dashboard: mapped and unmapped assets, mapped area, overlapping pairs. */
    @GetMapping("/summary")
    public Map<String, Object> summary() {
        return layers.summary();
    }

    @GetMapping(value = "/layers/land-assets", produces = {GEO_JSON, MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<String> landAssetsLayer() {
        return geo(layers.landAssets());
    }

    @GetMapping(value = "/layers/vacant-lands", produces = {GEO_JSON, MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<String> vacantLandsLayer() {
        return geo(layers.vacantLands());
    }

    @GetMapping(value = "/layers/encroachments", produces = {GEO_JSON, MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<String> encroachmentsLayer() {
        return geo(layers.encroachments());
    }

    /** Downloads boundaries as a GeoJSON file. Defaults to the current boundary of every asset. */
    @GetMapping(value = "/export", produces = {GEO_JSON, MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<String> export(
            @RequestParam(name = "landAssetId", required = false) Long landAssetId,
            @RequestParam(name = "currentOnly", defaultValue = "true") boolean currentOnly) {
        return ResponseEntity.ok()
                .contentType(GEO_JSON_TYPE)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"land-boundaries.geojson\"")
                .body(boundaries.export(landAssetId, currentOnly));
    }

    /**
     * Imports a GeoJSON FeatureCollection (form field "file"). Each feature needs
     * properties.assetCode or properties.landAssetId. Each one becomes the new current
     * boundary of its asset, and the previous boundary stays as history.
     */
    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public BoundaryImportResult importFile(
            @RequestParam(name = "file") MultipartFile file,
            @RequestParam(name = "rejectOverlap", defaultValue = "false") boolean rejectOverlap,
            Authentication authentication) {
        String user = authentication == null || authentication.getName() == null ? "unknown" : authentication.getName();
        return importer.importFile(file, rejectOverlap, user);
    }

    /** Every pair of current boundaries that overlap. */
    @GetMapping("/overlaps")
    public List<BoundaryOverlapPairResponse> overlaps() {
        return boundaries.allOverlaps();
    }

    /** Land assets that have no boundary on the map yet. */
    @GetMapping("/unmapped-assets")
    public List<Map<String, Object>> unmappedAssets() {
        schema.requireReady();
        return assets.withoutBoundary();
    }

    private static ResponseEntity<String> geo(String body) {
        return ResponseEntity.ok().contentType(GEO_JSON_TYPE).body(body);
    }
}
