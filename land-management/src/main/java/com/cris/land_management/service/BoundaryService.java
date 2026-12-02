package com.cris.land_management.service;

import com.cris.land_management.dto.BoundaryOverlapPairResponse;
import com.cris.land_management.dto.BoundaryOverlapResponse;
import com.cris.land_management.dto.BoundaryResponse;
import com.cris.land_management.repository.BoundaryGeoRepository;
import com.cris.land_management.repository.BoundaryGeoRepository.BoundaryRow;
import com.cris.land_management.repository.BoundaryGeoRepository.GeometryInfo;
import com.cris.land_management.repository.BoundaryGeoRepository.OverlapPairRow;
import com.cris.land_management.repository.BoundaryGeoRepository.OverlapRow;
import com.cris.land_management.repository.BoundaryGeoRepository.ParsedFeature;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Business rules for boundaries:
 *  - a boundary is a Polygon or MultiPolygon in WGS84 (longitude, latitude), and must be valid;
 *  - each new survey of an asset becomes the next version and the current one; old versions stay;
 *  - the area and perimeter are always calculated by PostGIS from the polygon, never typed in;
 *  - overlap with the current boundaries of other assets can be reported or refused.
 */
@Service
public class BoundaryService {

    // A rough box around India (longitude, latitude). Catches swapped latitude/longitude.
    private static final double INDIA_MIN_LON = 66.0;
    private static final double INDIA_MAX_LON = 100.0;
    private static final double INDIA_MIN_LAT = 6.0;
    private static final double INDIA_MAX_LAT = 38.0;

    private final BoundaryGeoRepository repo;
    private final AssetLookup assets;
    private final GisSchemaInitializer schema;

    @Value("${app.gis.restrict-to-india:true}")
    private boolean restrictToIndia;

    @Value("${app.gis.min-overlap-sqm:1.0}")
    private double minOverlapSqm;

    public BoundaryService(BoundaryGeoRepository repo, AssetLookup assets, GisSchemaInitializer schema) {
        this.repo = repo;
        this.assets = assets;
        this.schema = schema;
    }

    /** What was created, used by the import to report each feature. */
    public record Created(long boundaryId, long landAssetId, String assetCode, int versionNo, int overlapCount) {
    }

    // ------------------------------------------------------------------------------------
    // Create, update, delete
    // ------------------------------------------------------------------------------------

    /**
     * Adds a boundary from a GeoJSON Feature (or a bare geometry plus defaultAssetId).
     * Returns the saved boundary as a GeoJSON Feature.
     */
    @Transactional
    public String create(String body, Long defaultAssetId, boolean rejectOverlap, String user) {
        schema.requireReady();
        Created c = createInternal(body, defaultAssetId, rejectOverlap, user, "MANUAL");
        return featureFor(c.boundaryId(), c.overlapCount());
    }

    /** Same as create, for one feature of an imported file. */
    @Transactional
    public Created createForImport(String featureText, boolean rejectOverlap, String user) {
        return createInternal(featureText, null, rejectOverlap, user, "GEOJSON_IMPORT");
    }

    private Created createInternal(String body, Long defaultAssetId, boolean rejectOverlap,
                                   String user, String defaultSource) {
        ParsedFeature p = parse(body);
        String geometry = geometryOf(p);
        if (geometry == null) {
            throw new GisException(400, "The Feature has no geometry. Send a Polygon or MultiPolygon.");
        }
        validateGeometry(geometry);
        long assetId = resolveAsset(p, defaultAssetId);
        String surveyDate = checkedDate(p.surveyDate());
        String source = blank(p.source()) ? defaultSource : p.source().trim();

        int version = repo.maxVersion(assetId) + 1;
        repo.clearCurrent(assetId);
        long id = repo.insert(assetId, version, true, geometry, surveyDate, source, p.remarks(), user);

        List<OverlapRow> overlaps = repo.overlapsFor(id, minOverlapSqm);
        if (rejectOverlap && !overlaps.isEmpty()) {
            // The exception rolls back the insert above.
            throw new GisException(409, overlapMessage(overlaps));
        }
        Map<Long, Map<String, Object>> info = assets.details(List.of(assetId));
        String code = info.containsKey(assetId) ? (String) info.get(assetId).get("assetCode") : null;
        return new Created(id, assetId, code, version, overlaps.size());
    }

    /**
     * Corrects a boundary in place (same version). Send a Feature with a new geometry and/or new
     * surveyDate, source or remarks. Fields you leave out stay as they are.
     */
    @Transactional
    public String update(long id, String body, boolean rejectOverlap) {
        schema.requireReady();
        BoundaryRow row = repo.findById(id).orElseThrow(() -> notFound(id));
        ParsedFeature p = parse(body);
        String geometry = geometryOf(p);
        String surveyDate = checkedDate(p.surveyDate());

        if (geometry != null) {
            validateGeometry(geometry);
            repo.updateGeometry(id, geometry);
        }
        repo.updateMeta(id, surveyDate, p.source(), p.remarks());

        int overlapCount = repo.overlapsFor(id, minOverlapSqm).size();
        if (rejectOverlap && geometry != null && overlapCount > 0) {
            throw new GisException(409, overlapMessage(repo.overlapsFor(id, minOverlapSqm)));
        }
        return featureFor(row.id(), overlapCount);
    }

    /** Makes an older version the current boundary of its asset again. */
    @Transactional
    public BoundaryResponse makeCurrent(long id) {
        schema.requireReady();
        BoundaryRow row = repo.findById(id).orElseThrow(() -> notFound(id));
        if (!row.current()) {
            repo.clearCurrent(row.landAssetId());
            repo.setCurrent(id);
        }
        return toResponse(repo.findById(id).orElseThrow(() -> notFound(id)), detailsFor(List.of(row.landAssetId())));
    }

    /**
     * Deletes one boundary version. If it was the current one, the newest remaining version
     * of that asset becomes current.
     */
    @Transactional
    public void delete(long id) {
        schema.requireReady();
        BoundaryRow row = repo.findById(id).orElseThrow(() -> notFound(id));
        repo.delete(id);
        if (row.current()) {
            repo.promoteLatest(row.landAssetId());
        }
    }

    // ------------------------------------------------------------------------------------
    // Reading
    // ------------------------------------------------------------------------------------

    /** One boundary as a GeoJSON Feature, with its overlap count. */
    @Transactional(readOnly = true)
    public String get(long id) {
        schema.requireReady();
        BoundaryRow row = repo.findById(id).orElseThrow(() -> notFound(id));
        return featureFor(row.id(), repo.overlapsFor(id, minOverlapSqm).size());
    }

    /** Boundary versions without polygons. Pass assetId = null for all assets. */
    @Transactional(readOnly = true)
    public List<BoundaryResponse> list(Long assetId, boolean currentOnly) {
        schema.requireReady();
        List<BoundaryRow> rows = repo.list(assetId == null ? 0L : assetId, currentOnly);
        Set<Long> ids = new LinkedHashSet<>();
        for (BoundaryRow r : rows) {
            ids.add(r.landAssetId());
        }
        Map<Long, Map<String, Object>> info = assets.details(ids);
        List<BoundaryResponse> out = new ArrayList<>(rows.size());
        for (BoundaryRow r : rows) {
            out.add(toResponse(r, info));
        }
        return out;
    }

    /**
     * Boundaries as one GeoJSON FeatureCollection, for download or backup.
     * Importing the same file again creates a new version of each asset.
     */
    @Transactional(readOnly = true)
    public String export(Long assetId, boolean currentOnly) {
        schema.requireReady();
        long asset = assetId == null ? 0L : assetId;
        Map<Long, String> geometryById = new java.util.HashMap<>();
        for (BoundaryGeoRepository.GeometryRow g : repo.geometries(asset, currentOnly)) {
            geometryById.put(g.boundaryId(), g.geometry());
        }
        List<BoundaryRow> rows = repo.list(asset, currentOnly);
        Set<Long> ids = new LinkedHashSet<>();
        for (BoundaryRow r : rows) {
            ids.add(r.landAssetId());
        }
        Map<Long, Map<String, Object>> info = assets.details(ids);
        List<String> features = new ArrayList<>();
        for (BoundaryRow row : rows) {
            String geometry = geometryById.get(row.id());
            if (geometry == null) {
                continue;
            }
            BoundaryResponse r = toResponse(row, info);
            features.add(GeoJsonUtil.feature(geometry, r.toProperties(), r.bbox()));
        }
        return GeoJsonUtil.featureCollection(features);
    }

    /** Parcels whose current boundary overlaps this boundary. */
    @Transactional(readOnly = true)
    public List<BoundaryOverlapResponse> overlaps(long id) {
        schema.requireReady();
        repo.findById(id).orElseThrow(() -> notFound(id));
        List<OverlapRow> rows = repo.overlapsFor(id, minOverlapSqm);
        Set<Long> ids = new LinkedHashSet<>();
        for (OverlapRow r : rows) {
            ids.add(r.landAssetId());
        }
        Map<Long, Map<String, Object>> info = assets.details(ids);
        List<BoundaryOverlapResponse> out = new ArrayList<>();
        for (OverlapRow r : rows) {
            out.add(new BoundaryOverlapResponse(r.boundaryId(), r.landAssetId(), codeOf(info, r.landAssetId()),
                    AreaUnits.round(r.overlapSqm(), 2), AreaUnits.round(r.overlapSqm() / AreaUnits.SQM_PER_HECTARE, 4)));
        }
        return out;
    }

    /** Every pair of current boundaries that overlap. */
    @Transactional(readOnly = true)
    public List<BoundaryOverlapPairResponse> allOverlaps() {
        schema.requireReady();
        List<OverlapPairRow> rows = repo.allOverlaps(minOverlapSqm);
        Set<Long> ids = new LinkedHashSet<>();
        for (OverlapPairRow r : rows) {
            ids.add(r.firstLandAssetId());
            ids.add(r.secondLandAssetId());
        }
        Map<Long, Map<String, Object>> info = assets.details(ids);
        List<BoundaryOverlapPairResponse> out = new ArrayList<>();
        for (OverlapPairRow r : rows) {
            out.add(new BoundaryOverlapPairResponse(
                    r.firstBoundaryId(), r.firstLandAssetId(), codeOf(info, r.firstLandAssetId()),
                    r.secondBoundaryId(), r.secondLandAssetId(), codeOf(info, r.secondLandAssetId()),
                    AreaUnits.round(r.overlapSqm(), 2), AreaUnits.round(r.overlapSqm() / AreaUnits.SQM_PER_HECTARE, 4)));
        }
        return out;
    }

    // ------------------------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------------------------

    private String featureFor(long id, int overlapCount) {
        BoundaryRow row = repo.findById(id).orElseThrow(() -> notFound(id));
        BoundaryResponse r = toResponse(row, detailsFor(List.of(row.landAssetId())));
        Map<String, Object> props = r.toProperties();
        props.put("overlapCount", overlapCount);
        return GeoJsonUtil.feature(repo.geometryJson(id), props, r.bbox());
    }

    private Map<Long, Map<String, Object>> detailsFor(List<Long> ids) {
        return assets.details(ids);
    }

    private BoundaryResponse toResponse(BoundaryRow r, Map<Long, Map<String, Object>> info) {
        Map<String, Object> asset = info.get(r.landAssetId());
        String code = asset == null ? null : (String) asset.get("assetCode");
        Double recorded = asset == null ? null : (Double) asset.get("area");
        String unit = asset == null ? null : (String) asset.get("areaUnit");

        Double sqm = AreaUnits.round(r.areaSqm(), 2);
        Double recordedSqm = AreaUnits.toSqm(recorded, unit);
        Double difference = null;
        if (r.areaSqm() != null && recordedSqm != null && recordedSqm > 0) {
            difference = AreaUnits.round((r.areaSqm() - recordedSqm) / recordedSqm * 100.0, 2);
        }
        List<Double> bbox = r.minX() == null || r.minY() == null || r.maxX() == null || r.maxY() == null
                ? null
                : List.of(r.minX(), r.minY(), r.maxX(), r.maxY());

        return new BoundaryResponse(
                r.id(), r.landAssetId(), code, r.versionNo(), r.current(), r.geometryType(),
                sqm,
                r.areaSqm() == null ? null : AreaUnits.round(r.areaSqm() / AreaUnits.SQM_PER_HECTARE, 4),
                r.areaSqm() == null ? null : AreaUnits.round(r.areaSqm() / AreaUnits.SQM_PER_ACRE, 4),
                AreaUnits.round(r.perimeterM(), 2),
                recorded, unit, difference,
                r.surveyDate(), r.source(), r.remarks(), r.createdBy(), r.createdAt(), r.updatedAt(),
                r.centerX(), r.centerY(), bbox);
    }

    private ParsedFeature parse(String body) {
        if (blank(body)) {
            throw new GisException(400, "The request body is empty. Send a GeoJSON Feature.");
        }
        try {
            return repo.parseFeature(body);
        } catch (RuntimeException e) {
            throw new GisException(400, "The body is not valid JSON. Send a GeoJSON Feature with a Polygon or MultiPolygon geometry.");
        }
    }

    /** The geometry text, or null when the body has none. */
    private static String geometryOf(ParsedFeature p) {
        String g = p.geometry();
        return blank(g) || "null".equals(g.trim()) ? null : g;
    }

    private void validateGeometry(String geometryJson) {
        GeometryInfo g;
        try {
            g = repo.inspect(geometryJson);
        } catch (RuntimeException e) {
            throw new GisException(400, "The geometry is not valid GeoJSON: " + GisSchemaInitializer.rootMessage(e));
        }
        if (g.empty()) {
            throw new GisException(400, "The geometry is empty. A boundary needs at least one polygon with coordinates.");
        }
        if (!"POLYGON".equals(g.type()) && !"MULTIPOLYGON".equals(g.type())) {
            throw new GisException(400, "Only Polygon and MultiPolygon geometries are accepted. This one is "
                    + g.type().toLowerCase() + ".");
        }
        if (!g.valid()) {
            throw new GisException(422, "The boundary is not a valid polygon: " + g.reason()
                    + ". Fix the shape (for example a self-crossing outline or an unclosed ring) and try again.");
        }
        if (g.minX() < -180 || g.maxX() > 180 || g.minY() < -90 || g.maxY() > 90) {
            throw new GisException(400, "Coordinates must be longitude and latitude in degrees (WGS84), in that order.");
        }
        if (restrictToIndia && (g.minX() < INDIA_MIN_LON || g.maxX() > INDIA_MAX_LON
                || g.minY() < INDIA_MIN_LAT || g.maxY() > INDIA_MAX_LAT)) {
            throw new GisException(400, "These coordinates fall outside India (longitude " + (int) INDIA_MIN_LON + " to "
                    + (int) INDIA_MAX_LON + ", latitude " + (int) INDIA_MIN_LAT + " to " + (int) INDIA_MAX_LAT
                    + "). GeoJSON uses [longitude, latitude] order, so check the two are not swapped. "
                    + "To allow other regions, set app.gis.restrict-to-india=false.");
        }
    }

    /** Finds the asset from properties.landAssetId, the landAssetId parameter, or properties.assetCode. */
    private long resolveAsset(ParsedFeature p, Long defaultAssetId) {
        Long id = null;
        if (!blank(p.landAssetId())) {
            try {
                id = Long.valueOf(p.landAssetId().trim());
            } catch (NumberFormatException e) {
                throw new GisException(400, "properties.landAssetId must be a number. You sent \"" + p.landAssetId() + "\".");
            }
        } else if (defaultAssetId != null) {
            id = defaultAssetId;
        }
        if (id != null) {
            if (!assets.exists(id)) {
                throw new GisException(404, "Land asset " + id + " was not found.");
            }
            return id;
        }
        if (!blank(p.assetCode())) {
            Long byCode = assets.findIdByCode(p.assetCode().trim());
            if (byCode == null) {
                throw new GisException(404, "No land asset has the asset code \"" + p.assetCode().trim() + "\".");
            }
            return byCode;
        }
        throw new GisException(400, "Say which land asset this boundary belongs to: set properties.landAssetId "
                + "or properties.assetCode in the Feature.");
    }

    /** Returns the date text unchanged when it is a valid yyyy-MM-dd date, or an empty text when missing. */
    private static String checkedDate(String text) {
        if (blank(text)) {
            return "";
        }
        try {
            LocalDate.parse(text.trim());
            return text.trim();
        } catch (DateTimeParseException e) {
            throw new GisException(400, "surveyDate must be a date like 2026-11-19. You sent \"" + text + "\".");
        }
    }

    private String overlapMessage(List<OverlapRow> overlaps) {
        Set<Long> ids = new LinkedHashSet<>();
        for (OverlapRow r : overlaps) {
            ids.add(r.landAssetId());
        }
        Map<Long, Map<String, Object>> info = assets.details(ids);
        StringBuilder sb = new StringBuilder("This boundary overlaps ").append(overlaps.size())
                .append(overlaps.size() == 1 ? " other parcel: " : " other parcels: ");
        int shown = 0;
        for (OverlapRow r : overlaps) {
            if (shown++ == 5) {
                sb.append(", and more");
                break;
            }
            if (shown > 1) {
                sb.append(", ");
            }
            String code = codeOf(info, r.landAssetId());
            sb.append(code == null ? "asset " + r.landAssetId() : code)
                    .append(" (").append(Math.round(r.overlapSqm())).append(" sq m)");
        }
        return sb.append(". Nothing was saved. Leave out rejectOverlap=true to save it anyway.").toString();
    }

    private static String codeOf(Map<Long, Map<String, Object>> info, long assetId) {
        Map<String, Object> m = info.get(assetId);
        return m == null ? null : (String) m.get("assetCode");
    }

    private static GisException notFound(long id) {
        return new GisException(404, "Boundary " + id + " was not found.");
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }
}
