package com.cris.land_management.service;

import com.cris.land_management.repository.BoundaryGeoRepository;
import com.cris.land_management.repository.BoundaryGeoRepository.GeometryRow;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Map layers as GeoJSON FeatureCollections. Every layer is drawn on the current boundary of
 * each land asset; the layer decides which assets appear and what the popup shows.
 *
 * The vacant land and encroachment layers read VacantLand and Encroachment with JPQL and rely on
 * these fields: VacantLand.landAsset, availableArea, areaUnit, status, proposedUse and
 * Encroachment.landAsset, caseNumber, status, encroacherName.
 */
@Service
public class GisLayerService {

    private final BoundaryGeoRepository repo;
    private final AssetLookup assets;
    private final GisSchemaInitializer schema;

    @PersistenceContext
    private EntityManager em;

    @Value("${app.gis.min-overlap-sqm:1.0}")
    private double minOverlapSqm;

    public GisLayerService(BoundaryGeoRepository repo, AssetLookup assets, GisSchemaInitializer schema) {
        this.repo = repo;
        this.assets = assets;
        this.schema = schema;
    }

    /** All land assets that have a current boundary. */
    @Transactional(readOnly = true)
    public String landAssets() {
        schema.requireReady();
        List<GeometryRow> geoms = repo.geometries(0L, true);
        Map<Long, Map<String, Object>> info = assets.details(assetIds(geoms));
        List<String> features = new ArrayList<>();
        for (GeometryRow g : geoms) {
            Map<String, Object> p = baseProperties("LAND_ASSET", g, info);
            features.add(GeoJsonUtil.feature(g.geometry(), p, null));
        }
        return GeoJsonUtil.featureCollection(features);
    }

    /** Land assets that have a vacant land record. */
    @Transactional(readOnly = true)
    public String vacantLands() {
        schema.requireReady();
        List<?> rows = em.createQuery(
                        "select v.landAsset.id, v.availableArea, v.areaUnit, v.status, v.proposedUse from VacantLand v")
                .getResultList();
        Map<Long, Map<String, Object>> byAsset = new HashMap<>();
        for (Object o : rows) {
            Object[] r = (Object[]) o;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("availableArea", r[1] == null ? null : ((Number) r[1]).doubleValue());
            m.put("vacantAreaUnit", AssetLookup.text(r[2]));
            m.put("vacantStatus", AssetLookup.text(r[3]));
            m.put("proposedUse", AssetLookup.text(r[4]));
            byAsset.put(((Number) r[0]).longValue(), m);
        }
        return layer("VACANT_LAND", byAsset);
    }

    /** Land assets that have at least one encroachment case, with the case numbers. */
    @Transactional(readOnly = true)
    public String encroachments() {
        schema.requireReady();
        List<?> rows = em.createQuery(
                        "select e.landAsset.id, e.caseNumber, e.status, e.encroacherName from Encroachment e order by e.id")
                .getResultList();
        Map<Long, List<Map<String, Object>>> cases = new HashMap<>();
        for (Object o : rows) {
            Object[] r = (Object[]) o;
            Map<String, Object> c = new LinkedHashMap<>();
            c.put("caseNumber", AssetLookup.text(r[1]));
            c.put("status", AssetLookup.text(r[2]));
            c.put("encroacherName", AssetLookup.text(r[3]));
            cases.computeIfAbsent(((Number) r[0]).longValue(), k -> new ArrayList<>()).add(c);
        }
        Map<Long, Map<String, Object>> byAsset = new HashMap<>();
        for (Map.Entry<Long, List<Map<String, Object>>> e : cases.entrySet()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("caseCount", e.getValue().size());
            m.put("cases", e.getValue());
            byAsset.put(e.getKey(), m);
        }
        return layer("ENCROACHMENT", byAsset);
    }

    /** Counts for a dashboard card. */
    @Transactional(readOnly = true)
    public Map<String, Object> summary() {
        schema.requireReady();
        List<GeometryRow> geoms = repo.geometries(0L, true);
        double totalSqm = 0;
        for (GeometryRow g : geoms) {
            totalSqm += g.areaSqm() == null ? 0 : g.areaSqm();
        }
        long total = assets.countAll();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("totalLandAssets", total);
        m.put("mappedLandAssets", geoms.size());
        m.put("unmappedLandAssets", Math.max(0, total - geoms.size()));
        m.put("mappedAreaHectares", AreaUnits.round(totalSqm / AreaUnits.SQM_PER_HECTARE, 4));
        m.put("overlappingPairs", repo.allOverlaps(minOverlapSqm).size());
        return m;
    }

    // ------------------------------------------------------------------------------------

    /** Draws the extra properties of one layer on the current boundary of each matching asset. */
    private String layer(String name, Map<Long, Map<String, Object>> extraByAsset) {
        List<GeometryRow> geoms = new ArrayList<>();
        for (GeometryRow g : repo.geometries(0L, true)) {
            if (extraByAsset.containsKey(g.landAssetId())) {
                geoms.add(g);
            }
        }
        Map<Long, Map<String, Object>> info = assets.details(assetIds(geoms));
        List<String> features = new ArrayList<>();
        for (GeometryRow g : geoms) {
            Map<String, Object> p = baseProperties(name, g, info);
            p.putAll(extraByAsset.get(g.landAssetId()));
            features.add(GeoJsonUtil.feature(g.geometry(), p, null));
        }
        return GeoJsonUtil.featureCollection(features);
    }

    private static Set<Long> assetIds(List<GeometryRow> geoms) {
        Set<Long> ids = new LinkedHashSet<>();
        for (GeometryRow g : geoms) {
            ids.add(g.landAssetId());
        }
        return ids;
    }

    private static Map<String, Object> baseProperties(String layerName, GeometryRow g,
                                                      Map<Long, Map<String, Object>> info) {
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("layer", layerName);
        p.put("boundaryId", g.boundaryId());
        p.put("landAssetId", g.landAssetId());
        p.put("versionNo", g.versionNo());
        p.put("areaSqm", AreaUnits.round(g.areaSqm(), 2));
        p.put("areaHectares", g.areaSqm() == null ? null : AreaUnits.round(g.areaSqm() / AreaUnits.SQM_PER_HECTARE, 4));
        p.put("perimeterM", AreaUnits.round(g.perimeterM(), 2));
        Map<String, Object> asset = info.get(g.landAssetId());
        if (asset != null) {
            p.putAll(asset);
        }
        return p;
    }
}
