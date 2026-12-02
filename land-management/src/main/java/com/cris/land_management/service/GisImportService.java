package com.cris.land_management.service;

import com.cris.land_management.dto.BoundaryImportResult;
import com.cris.land_management.repository.BoundaryGeoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Imports a GeoJSON file. Every feature is saved on its own, so one bad polygon does not stop
 * the others, and the result lists what happened to each feature.
 *
 * Each imported feature becomes a new version of its land asset and the current boundary,
 * and the previous boundary is kept as history.
 */
@Service
public class GisImportService {

    private static final int MAX_FEATURES = 2000;

    private final BoundaryGeoRepository repo;
    private final BoundaryService boundaries;
    private final GisSchemaInitializer schema;
    private final TransactionTemplate tx;

    public GisImportService(BoundaryGeoRepository repo, BoundaryService boundaries,
                            GisSchemaInitializer schema, PlatformTransactionManager transactionManager) {
        this.repo = repo;
        this.boundaries = boundaries;
        this.schema = schema;
        this.tx = new TransactionTemplate(transactionManager);
    }

    public BoundaryImportResult importFile(MultipartFile file, boolean rejectOverlap, String user) {
        schema.requireReady();
        if (file == null || file.isEmpty()) {
            throw new GisException(400, "Choose a .geojson or .json file to import.");
        }
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        if (!name.endsWith(".geojson") && !name.endsWith(".json")) {
            throw new GisException(400, "Only .geojson and .json files can be imported.");
        }

        String text;
        try {
            text = new String(file.getBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new GisException(400, "The file could not be read.");
        }
        if (text.startsWith("﻿")) {
            text = text.substring(1);
        }

        List<String[]> features;
        try {
            features = repo.extractFeatures(text);
        } catch (RuntimeException e) {
            throw new GisException(400, "The file is not valid GeoJSON. Use a FeatureCollection where each Feature has "
                    + "properties.assetCode (or landAssetId) and a Polygon or MultiPolygon geometry.");
        }
        if (features.isEmpty()) {
            throw new GisException(400, "No features were found. The file must be a GeoJSON FeatureCollection "
                    + "(or a single Feature) that lists the parcels under \"features\".");
        }
        if (features.size() > MAX_FEATURES) {
            throw new GisException(400, "The file has " + features.size() + " features. Import at most "
                    + MAX_FEATURES + " at a time.");
        }

        List<BoundaryImportResult.Item> items = new ArrayList<>(features.size());
        int imported = 0;
        for (String[] f : features) {
            int index = Integer.parseInt(f[0]);
            try {
                BoundaryService.Created c = tx.execute(status -> boundaries.createForImport(f[1], rejectOverlap, user));
                if (c == null) {
                    throw new GisException(500, "Nothing was saved.");
                }
                imported++;
                items.add(new BoundaryImportResult.Item(index, "IMPORTED", c.boundaryId(), c.assetCode(),
                        c.versionNo(), c.overlapCount(), null));
            } catch (GisException e) {
                items.add(new BoundaryImportResult.Item(index, "FAILED", null, null, null, null, e.getMessage()));
            } catch (RuntimeException e) {
                items.add(new BoundaryImportResult.Item(index, "FAILED", null, null, null, null,
                        "Unexpected error: " + GisSchemaInitializer.rootMessage(e)));
            }
        }
        return new BoundaryImportResult(features.size(), imported, features.size() - imported, items);
    }
}
