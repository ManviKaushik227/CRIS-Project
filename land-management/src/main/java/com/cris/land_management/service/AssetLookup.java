package com.cris.land_management.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads land asset details for the GIS module with JPQL, so this module does not depend on the
 * LandAsset class's getters or on its table name. It only relies on these LandAsset fields:
 * id, assetCode, plotNumber, zone, division, station, state, district, village, area, areaUnit,
 * status and landUse. If one of them is named differently in your entity, change the JPQL below.
 */
@Component
public class AssetLookup {

    private static final Logger log = LoggerFactory.getLogger(AssetLookup.class);

    private static final int CHUNK = 1000;

    private static final String DETAILS_JPQL =
            "select a.id, a.assetCode, a.plotNumber, a.zone, a.division, a.station, a.state, "
                    + "a.district, a.village, a.area, a.areaUnit, a.status, a.landUse "
                    + "from LandAsset a where a.id in (:ids)";

    /** Used when DETAILS_JPQL cannot run because a field is named differently in LandAsset. */
    private static final String MINIMAL_JPQL =
            "select a.id, a.assetCode from LandAsset a where a.id in (:ids)";

    @PersistenceContext
    private EntityManager em;

    public boolean exists(long id) {
        Object n = em.createQuery("select count(a) from LandAsset a where a.id = :id")
                .setParameter("id", id)
                .getSingleResult();
        return ((Number) n).longValue() > 0;
    }

    /** The id of the asset with this asset code, or null. */
    public Long findIdByCode(String assetCode) {
        List<?> r = em.createQuery("select a.id from LandAsset a where a.assetCode = :code")
                .setParameter("code", assetCode)
                .setMaxResults(1)
                .getResultList();
        return r.isEmpty() ? null : ((Number) r.get(0)).longValue();
    }

    public long countAll() {
        return ((Number) em.createQuery("select count(a) from LandAsset a").getSingleResult()).longValue();
    }

    /** Asset details by asset id. Keys: assetCode, plotNumber, zone, division, station, state, district, village, area, areaUnit, status, landUse. */
    public Map<Long, Map<String, Object>> details(Collection<Long> ids) {
        Map<Long, Map<String, Object>> out = new HashMap<>();
        List<Long> all = new ArrayList<>(new java.util.LinkedHashSet<>(ids));
        for (int i = 0; i < all.size(); i += CHUNK) {
            List<Long> chunk = all.subList(i, Math.min(all.size(), i + CHUNK));
            boolean full = true;
            List<?> rows;
            try {
                rows = em.createQuery(DETAILS_JPQL).setParameter("ids", chunk).getResultList();
            } catch (RuntimeException e) {
                // A LandAsset field used above is probably named differently. Keep the module working
                // with the asset code only, and say what to fix.
                log.warn("GIS: could not read all LandAsset fields ({}). Showing the asset code only. "
                        + "Update DETAILS_JPQL in AssetLookup to match your LandAsset entity.", GisSchemaInitializer.rootMessage(e));
                full = false;
                rows = em.createQuery(MINIMAL_JPQL).setParameter("ids", chunk).getResultList();
            }
            for (Object o : rows) {
                Object[] r = (Object[]) o;
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("assetCode", text(r[1]));
                if (full) {
                    m.put("plotNumber", text(r[2]));
                    m.put("zone", text(r[3]));
                    m.put("division", text(r[4]));
                    m.put("station", text(r[5]));
                    m.put("state", text(r[6]));
                    m.put("district", text(r[7]));
                    m.put("village", text(r[8]));
                    m.put("area", r[9] == null ? null : ((Number) r[9]).doubleValue());
                    m.put("areaUnit", text(r[10]));
                    m.put("status", text(r[11]));
                    m.put("landUse", text(r[12]));
                }
                out.put(((Number) r[0]).longValue(), m);
            }
        }
        return out;
    }

    /** Land assets that have no current boundary yet, as id, assetCode, station, status. */
    public List<Map<String, Object>> withoutBoundary() {
        List<?> rows = em.createQuery(
                        "select a.id, a.assetCode, a.station, a.status from LandAsset a "
                                + "where not exists (select 1 from LandBoundary b "
                                + "where b.landAsset = a and b.currentFlag = true) "
                                + "order by a.assetCode")
                .getResultList();
        List<Map<String, Object>> out = new ArrayList<>();
        for (Object o : rows) {
            Object[] r = (Object[]) o;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("landAssetId", ((Number) r[0]).longValue());
            m.put("assetCode", text(r[1]));
            m.put("station", text(r[2]));
            m.put("status", text(r[3]));
            out.add(m);
        }
        return out;
    }

    /** Text for any value, including enums. Null stays null. */
    static String text(Object o) {
        return o == null ? null : String.valueOf(o);
    }
}
