package com.cris.land_management.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Every read and write of the land_boundaries table goes through this class, using native
 * PostGIS SQL. PostGIS does the spatial work (parsing GeoJSON, area, perimeter, validity,
 * overlap), so no Hibernate Spatial or JTS library is needed.
 *
 * Two rules keep these queries safe with Hibernate:
 *  - no "::" casts (written as CAST(x AS type) instead), because ":" starts a parameter name;
 *  - no null parameters. Optional text is passed as "" and turned into NULL inside the SQL.
 */
@Repository
public class BoundaryGeoRepository {

    // ------------------------------------------------------------------------------------
    // Result shapes
    // ------------------------------------------------------------------------------------

    public record GeometryInfo(String type, boolean valid, String reason, boolean empty,
                               double minX, double minY, double maxX, double maxY) {
    }

    /** The parts of a GeoJSON Feature (or bare geometry) this module cares about. */
    public record ParsedFeature(String geometry, String landAssetId, String assetCode,
                                String surveyDate, String source, String remarks) {
    }

    public record BoundaryRow(long id, long landAssetId, int versionNo, boolean current,
                              String geometryType, Double areaSqm, Double perimeterM,
                              String surveyDate, String source, String remarks, String createdBy,
                              String createdAt, String updatedAt,
                              Double minX, Double minY, Double maxX, Double maxY,
                              Double centerX, Double centerY) {
    }

    public record GeometryRow(long boundaryId, long landAssetId, int versionNo,
                              Double areaSqm, Double perimeterM, String geometry) {
    }

    public record OverlapRow(long boundaryId, long landAssetId, double overlapSqm) {
    }

    public record OverlapPairRow(long firstBoundaryId, long firstLandAssetId,
                                 long secondBoundaryId, long secondLandAssetId, double overlapSqm) {
    }

    // ------------------------------------------------------------------------------------
    // SQL
    // ------------------------------------------------------------------------------------

    /** Turns GeoJSON text into a 2D WGS84 geometry named g. Fails when the text is not GeoJSON. */
    private static final String GEOM_FROM_JSON =
            "SELECT ST_SetSRID(ST_Force2D(ST_GeomFromGeoJSON(CAST(:geom AS text))), 4326) AS g";

    static final String SQL_INSPECT = """
            SELECT GeometryType(g), ST_IsValid(g), ST_IsValidReason(g), ST_IsEmpty(g),
                   ST_XMin(g), ST_YMin(g), ST_XMax(g), ST_YMax(g)
            FROM (""" + GEOM_FROM_JSON + """
            ) s
            """;

    static final String SQL_PARSE_FEATURE = """
            SELECT CASE WHEN j->>'type' = 'Feature' THEN CAST(j->'geometry' AS text)
                        ELSE CAST(j AS text) END,
                   CASE WHEN j->>'type' = 'Feature' THEN j->'properties'->>'landAssetId' END,
                   CASE WHEN j->>'type' = 'Feature' THEN j->'properties'->>'assetCode' END,
                   CASE WHEN j->>'type' = 'Feature' THEN j->'properties'->>'surveyDate' END,
                   CASE WHEN j->>'type' = 'Feature' THEN j->'properties'->>'source' END,
                   CASE WHEN j->>'type' = 'Feature' THEN j->'properties'->>'remarks' END
            FROM (SELECT CAST(:body AS jsonb) AS j) s
            """;

    static final String SQL_EXTRACT_FEATURES = """
            SELECT t.ord, CAST(t.f AS text)
            FROM (SELECT CAST(:body AS jsonb) AS j) s,
                 jsonb_array_elements(
                     CASE s.j->>'type'
                         WHEN 'FeatureCollection' THEN s.j->'features'
                         WHEN 'Feature' THEN jsonb_build_array(s.j)
                         ELSE CAST('[]' AS jsonb)
                     END) WITH ORDINALITY AS t(f, ord)
            ORDER BY t.ord
            """;

    static final String SQL_INSERT = """
            INSERT INTO land_boundaries
                (land_asset_id, version_no, is_current, survey_date, source, remarks, created_by,
                 created_at, updated_at, geometry_type, area_sqm, perimeter_m, geom)
            SELECT :assetId, :versionNo, :isCurrent,
                   CAST(NULLIF(:surveyDate, '') AS date), NULLIF(:source, ''),
                   NULLIF(:remarks, ''), NULLIF(:createdBy, ''),
                   now(), now(), GeometryType(g),
                   ST_Area(CAST(g AS geography)), ST_Perimeter(CAST(g AS geography)), g
            FROM (""" + GEOM_FROM_JSON + """
            ) s
            RETURNING id
            """;

    static final String SQL_UPDATE_GEOMETRY = """
            UPDATE land_boundaries
            SET geom = s.g,
                geometry_type = GeometryType(s.g),
                area_sqm = ST_Area(CAST(s.g AS geography)),
                perimeter_m = ST_Perimeter(CAST(s.g AS geography)),
                updated_at = now()
            FROM (""" + GEOM_FROM_JSON + """
            ) s
            WHERE land_boundaries.id = :id
            """;

    static final String SQL_UPDATE_META = """
            UPDATE land_boundaries
            SET survey_date = COALESCE(CAST(NULLIF(:surveyDate, '') AS date), survey_date),
                source = COALESCE(NULLIF(:source, ''), source),
                remarks = COALESCE(NULLIF(:remarks, ''), remarks),
                updated_at = now()
            WHERE id = :id
            """;

    static final String SQL_CLEAR_CURRENT = """
            UPDATE land_boundaries SET is_current = false, updated_at = now()
            WHERE land_asset_id = :assetId AND is_current
            """;

    static final String SQL_SET_CURRENT = """
            UPDATE land_boundaries SET is_current = true, updated_at = now() WHERE id = :id
            """;

    static final String SQL_PROMOTE_LATEST = """
            UPDATE land_boundaries SET is_current = true, updated_at = now()
            WHERE id = (SELECT id FROM land_boundaries
                        WHERE land_asset_id = :assetId ORDER BY version_no DESC LIMIT 1)
            """;

    static final String SQL_DELETE = "DELETE FROM land_boundaries WHERE id = :id";

    static final String SQL_MAX_VERSION =
            "SELECT COALESCE(MAX(version_no), 0) FROM land_boundaries WHERE land_asset_id = :assetId";

    static final String SQL_GEOMETRY_JSON =
            "SELECT ST_AsGeoJSON(geom) FROM land_boundaries WHERE id = :id";

    private static final String SELECT_META = """
            SELECT b.id, b.land_asset_id, b.version_no, b.is_current, b.geometry_type,
                   b.area_sqm, b.perimeter_m, CAST(b.survey_date AS varchar), b.source, b.remarks,
                   b.created_by, CAST(b.created_at AS varchar), CAST(b.updated_at AS varchar),
                   ST_XMin(b.geom), ST_YMin(b.geom), ST_XMax(b.geom), ST_YMax(b.geom),
                   ST_X(ST_PointOnSurface(b.geom)), ST_Y(ST_PointOnSurface(b.geom))
            FROM land_boundaries b
            """;

    static final String SQL_FIND_BY_ID = SELECT_META + " WHERE b.id = :id";

    static final String SQL_LIST = SELECT_META + """
            WHERE (:assetId = 0 OR b.land_asset_id = :assetId)
              AND (:currentOnly = false OR b.is_current)
            ORDER BY b.land_asset_id, b.version_no DESC
            """;

    static final String SQL_GEOMETRIES = """
            SELECT b.id, b.land_asset_id, b.version_no, b.area_sqm, b.perimeter_m, ST_AsGeoJSON(b.geom)
            FROM land_boundaries b
            WHERE b.geom IS NOT NULL
              AND (:assetId = 0 OR b.land_asset_id = :assetId)
              AND (:currentOnly = false OR b.is_current)
            ORDER BY b.land_asset_id, b.version_no
            """;

    static final String SQL_OVERLAPS_FOR = """
            SELECT x.id, x.land_asset_id, x.overlap_sqm
            FROM (SELECT b.id, b.land_asset_id,
                         ST_Area(CAST(ST_CollectionExtract(ST_Intersection(a.geom, b.geom), 3) AS geography)) AS overlap_sqm
                  FROM land_boundaries a
                  JOIN land_boundaries b
                    ON b.id <> a.id AND b.is_current AND b.land_asset_id <> a.land_asset_id
                   AND b.geom && a.geom AND ST_Intersects(a.geom, b.geom)
                  WHERE a.id = :id) x
            WHERE x.overlap_sqm > :minSqm
            ORDER BY x.overlap_sqm DESC
            """;

    static final String SQL_ALL_OVERLAPS = """
            SELECT x.a_id, x.a_asset, x.b_id, x.b_asset, x.overlap_sqm
            FROM (SELECT a.id AS a_id, a.land_asset_id AS a_asset, b.id AS b_id, b.land_asset_id AS b_asset,
                         ST_Area(CAST(ST_CollectionExtract(ST_Intersection(a.geom, b.geom), 3) AS geography)) AS overlap_sqm
                  FROM land_boundaries a
                  JOIN land_boundaries b
                    ON a.id < b.id AND a.is_current AND b.is_current AND a.land_asset_id <> b.land_asset_id
                   AND a.geom && b.geom AND ST_Intersects(a.geom, b.geom)) x
            WHERE x.overlap_sqm > :minSqm
            ORDER BY x.overlap_sqm DESC
            """;

    static final String SQL_POSTGIS_VERSION = "SELECT PostGIS_Version()";

    // ------------------------------------------------------------------------------------
    // Queries and updates
    // ------------------------------------------------------------------------------------

    @PersistenceContext
    private EntityManager em;

    /** Checks a geometry (GeoJSON text). Throws when the text is not valid GeoJSON. */
    public GeometryInfo inspect(String geometryJson) {
        Object[] r = one(em.createNativeQuery(SQL_INSPECT).setParameter("geom", geometryJson));
        return new GeometryInfo(str(r[0]) == null ? "" : str(r[0]).toUpperCase(),
                Boolean.TRUE.equals(r[1]), str(r[2]), Boolean.TRUE.equals(r[3]),
                num(r[4]), num(r[5]), num(r[6]), num(r[7]));
    }

    /** Splits a GeoJSON Feature (or a bare geometry) into the parts this module uses. */
    public ParsedFeature parseFeature(String body) {
        Object[] r = one(em.createNativeQuery(SQL_PARSE_FEATURE).setParameter("body", body));
        return new ParsedFeature(str(r[0]), str(r[1]), str(r[2]), str(r[3]), str(r[4]), str(r[5]));
    }

    /** Lists the features of a FeatureCollection (or the single Feature) as [position, featureText]. */
    public List<String[]> extractFeatures(String body) {
        List<String[]> out = new ArrayList<>();
        for (Object[] r : rows(em.createNativeQuery(SQL_EXTRACT_FEATURES).setParameter("body", body))) {
            out.add(new String[]{String.valueOf(((Number) r[0]).longValue()), str(r[1])});
        }
        return out;
    }

    public long insert(long assetId, int versionNo, boolean current, String geometryJson,
                       String surveyDate, String source, String remarks, String createdBy) {
        Query q = em.createNativeQuery(SQL_INSERT)
                .setParameter("assetId", assetId)
                .setParameter("versionNo", versionNo)
                .setParameter("isCurrent", current)
                .setParameter("surveyDate", nz(surveyDate))
                .setParameter("source", nz(source))
                .setParameter("remarks", nz(remarks))
                .setParameter("createdBy", nz(createdBy))
                .setParameter("geom", geometryJson);
        return ((Number) q.getSingleResult()).longValue();
    }

    public void updateGeometry(long id, String geometryJson) {
        em.createNativeQuery(SQL_UPDATE_GEOMETRY)
                .setParameter("geom", geometryJson)
                .setParameter("id", id)
                .executeUpdate();
    }

    public void updateMeta(long id, String surveyDate, String source, String remarks) {
        em.createNativeQuery(SQL_UPDATE_META)
                .setParameter("surveyDate", nz(surveyDate))
                .setParameter("source", nz(source))
                .setParameter("remarks", nz(remarks))
                .setParameter("id", id)
                .executeUpdate();
    }

    public void clearCurrent(long assetId) {
        em.createNativeQuery(SQL_CLEAR_CURRENT).setParameter("assetId", assetId).executeUpdate();
    }

    public void setCurrent(long id) {
        em.createNativeQuery(SQL_SET_CURRENT).setParameter("id", id).executeUpdate();
    }

    public void promoteLatest(long assetId) {
        em.createNativeQuery(SQL_PROMOTE_LATEST).setParameter("assetId", assetId).executeUpdate();
    }

    public void delete(long id) {
        em.createNativeQuery(SQL_DELETE).setParameter("id", id).executeUpdate();
    }

    public int maxVersion(long assetId) {
        Object r = em.createNativeQuery(SQL_MAX_VERSION).setParameter("assetId", assetId).getSingleResult();
        return ((Number) r).intValue();
    }

    /** The boundary as GeoJSON geometry text, or null when there is none. */
    public String geometryJson(long id) {
        List<?> r = em.createNativeQuery(SQL_GEOMETRY_JSON).setParameter("id", id).getResultList();
        return r.isEmpty() ? null : str(r.get(0));
    }

    public Optional<BoundaryRow> findById(long id) {
        List<Object[]> r = rows(em.createNativeQuery(SQL_FIND_BY_ID).setParameter("id", id));
        return r.isEmpty() ? Optional.empty() : Optional.of(toBoundary(r.get(0)));
    }

    /** Boundaries of one asset (assetId > 0) or of all assets (assetId = 0). */
    public List<BoundaryRow> list(long assetId, boolean currentOnly) {
        List<BoundaryRow> out = new ArrayList<>();
        for (Object[] r : rows(em.createNativeQuery(SQL_LIST)
                .setParameter("assetId", assetId)
                .setParameter("currentOnly", currentOnly))) {
            out.add(toBoundary(r));
        }
        return out;
    }

    /** Boundaries with their polygons, for the map layers and for export. */
    public List<GeometryRow> geometries(long assetId, boolean currentOnly) {
        List<GeometryRow> out = new ArrayList<>();
        for (Object[] r : rows(em.createNativeQuery(SQL_GEOMETRIES)
                .setParameter("assetId", assetId)
                .setParameter("currentOnly", currentOnly))) {
            out.add(new GeometryRow(lng(r[0]), lng(r[1]), ((Number) r[2]).intValue(),
                    dbl(r[3]), dbl(r[4]), str(r[5])));
        }
        return out;
    }

    public List<OverlapRow> overlapsFor(long id, double minSqm) {
        List<OverlapRow> out = new ArrayList<>();
        for (Object[] r : rows(em.createNativeQuery(SQL_OVERLAPS_FOR)
                .setParameter("id", id)
                .setParameter("minSqm", minSqm))) {
            out.add(new OverlapRow(lng(r[0]), lng(r[1]), num(r[2])));
        }
        return out;
    }

    public List<OverlapPairRow> allOverlaps(double minSqm) {
        List<OverlapPairRow> out = new ArrayList<>();
        for (Object[] r : rows(em.createNativeQuery(SQL_ALL_OVERLAPS).setParameter("minSqm", minSqm))) {
            out.add(new OverlapPairRow(lng(r[0]), lng(r[1]), lng(r[2]), lng(r[3]), num(r[4])));
        }
        return out;
    }

    public String postgisVersion() {
        return str(em.createNativeQuery(SQL_POSTGIS_VERSION).getSingleResult());
    }

    // ------------------------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------------------------

    private static BoundaryRow toBoundary(Object[] r) {
        return new BoundaryRow(lng(r[0]), lng(r[1]), ((Number) r[2]).intValue(), Boolean.TRUE.equals(r[3]),
                str(r[4]), dbl(r[5]), dbl(r[6]), str(r[7]), str(r[8]), str(r[9]), str(r[10]),
                iso(str(r[11])), iso(str(r[12])),
                dbl(r[13]), dbl(r[14]), dbl(r[15]), dbl(r[16]), dbl(r[17]), dbl(r[18]));
    }

    private static List<Object[]> rows(Query q) {
        List<?> raw = q.getResultList();
        List<Object[]> out = new ArrayList<>(raw.size());
        for (Object o : raw) {
            out.add(o instanceof Object[] a ? a : new Object[]{o});
        }
        return out;
    }

    private static Object[] one(Query q) {
        List<Object[]> r = rows(q);
        if (r.isEmpty()) {
            throw new IllegalStateException("The query returned no row.");
        }
        return r.get(0);
    }

    private static String nz(String s) {
        return s == null ? "" : s.trim();
    }

    private static String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    private static long lng(Object o) {
        return ((Number) o).longValue();
    }

    private static Double dbl(Object o) {
        return o == null ? null : ((Number) o).doubleValue();
    }

    private static double num(Object o) {
        return o == null ? 0.0 : ((Number) o).doubleValue();
    }

    /** "2026-11-19 10:07:22.123456" becomes "2026-11-19T10:07:22.123456". */
    private static String iso(String ts) {
        return ts == null ? null : ts.replace(' ', 'T');
    }
}
