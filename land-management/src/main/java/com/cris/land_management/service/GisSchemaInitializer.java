package com.cris.land_management.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Prepares PostGIS when the application starts:
 *  1. turns on the PostGIS extension in the database,
 *  2. adds the "geom" column to land_boundaries (Hibernate creates the rest of the table),
 *  3. adds a spatial index so map and overlap queries stay fast,
 *  4. makes sure each land asset can have only one current boundary.
 *
 * Every step is safe to run again. If something fails (for example PostGIS is not installed),
 * the rest of the application still starts. The GIS endpoints then answer 503 with the reason.
 */
@Component
public class GisSchemaInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(GisSchemaInitializer.class);

    @PersistenceContext
    private EntityManager em;

    private final TransactionTemplate tx;

    private volatile boolean ready = false;
    private volatile String problem = "GIS setup has not run yet.";

    public GisSchemaInitializer(PlatformTransactionManager transactionManager) {
        this.tx = new TransactionTemplate(transactionManager);
    }

    @Override
    public void run(ApplicationArguments args) {
        String current = "";
        try {
            current = "turning on the PostGIS extension";
            step("CREATE EXTENSION IF NOT EXISTS postgis");

            current = "adding the geom column to land_boundaries";
            step("ALTER TABLE land_boundaries ADD COLUMN IF NOT EXISTS geom geometry(Geometry, 4326)");

            current = "creating the spatial index";
            step("CREATE INDEX IF NOT EXISTS idx_land_boundaries_geom ON land_boundaries USING GIST (geom)");

            current = "creating the one-current-boundary rule";
            step("CREATE UNIQUE INDEX IF NOT EXISTS uq_land_boundaries_one_current ON land_boundaries (land_asset_id) WHERE is_current");

            ready = true;
            problem = null;
            log.info("GIS module is ready (PostGIS enabled, land_boundaries prepared).");
        } catch (RuntimeException e) {
            ready = false;
            problem = "Failed while " + current + ": " + rootMessage(e)
                    + ". Install PostGIS for your PostgreSQL version, then run CREATE EXTENSION postgis; in the database, "
                    + "and make sure spring.jpa.hibernate.ddl-auto=update so the land_boundaries table is created.";
            log.error("GIS module is NOT ready. {}", problem);
        }
    }

    private void step(String sql) {
        tx.executeWithoutResult(status -> em.createNativeQuery(sql).executeUpdate());
    }

    public boolean isReady() {
        return ready;
    }

    public String getProblem() {
        return problem;
    }

    /** Throws a 503 with the reason when PostGIS is not set up. */
    public void requireReady() {
        if (!ready) {
            throw new GisException(503, "The GIS module is not ready. " + problem);
        }
    }

    static String rootMessage(Throwable t) {
        Throwable root = t;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        String m = root.getMessage() == null ? root.getClass().getSimpleName() : root.getMessage();
        int newline = m.indexOf('\n');
        if (newline > 0) {
            m = m.substring(0, newline);
        }
        return m.length() > 220 ? m.substring(0, 220) + "..." : m;
    }
}
