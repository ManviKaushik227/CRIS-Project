package com.cris.land_management.service;

import com.cris.land_management.dto.LspsReportType;
import com.cris.land_management.dto.ReportTable;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Validates input, calls the LSPS API (fresh, every time) and turns the response into a table.
 * No state is kept between calls, so concurrent users never share data.
 */
@Service
public class LspsReportService {

    private static final Logger log = LoggerFactory.getLogger(LspsReportService.class);
    private static final Pattern SAFE_VALUE = Pattern.compile("^[A-Za-z0-9 _./:()-]{1,100}$");

    private final LspsApiClient client;

    public LspsReportService(LspsApiClient client) {
        this.client = client;
    }

    public ReportTable fetch(LspsReportType report, Map<String, String> rawParams) {
        Map<String, String> params = validate(report, rawParams);

        String body = client.get(report, params);

        if (body == null || body.isBlank()) {
            return emptyOrInvalid(report);
        }

        Object json;
        try {
            json = MiniJson.parse(body);
        } catch (RuntimeException e) {
            log.error("LSPS report '{}' unexpected response: path={} reason={}",
                    report.getTitle(), report.getPath(), e.getMessage());
            throw new LspsReportException(502, "Unable to process the report data at present.", e);
        }

        ReportTable table = ReportTable.fromJson(json);
        if (table.isEmpty()) {
            return emptyOrInvalid(report);
        }
        return table;
    }

    private ReportTable emptyOrInvalid(LspsReportType report) {
        if (report == LspsReportType.APPLICATION_TIMELINE) {
            throw new LspsReportException(404, "No application details found for the entered Application ID.");
        }
        return ReportTable.fromJson(null); // empty table -> "No records found."
    }

    /** Keeps only the filters this report allows, checks required ones, and rejects odd characters. */
    private Map<String, String> validate(LspsReportType report, Map<String, String> raw) {
        Map<String, String> clean = new LinkedHashMap<>();
        for (String name : report.getAllowedParams()) {
            String v = raw == null ? null : raw.get(name);
            if (v == null || v.isBlank()) {
                continue;
            }
            v = v.trim();
            if (!SAFE_VALUE.matcher(v).matches()) {
                throw new LspsReportException(400, "Invalid value for " + name + ".");
            }
            clean.put(name, v);
        }
        for (String name : report.getRequiredParams()) {
            if (!clean.containsKey(name)) {
                String label = "applnid".equals(name) ? "Application ID" : name;
                throw new LspsReportException(400, label + " is required.");
            }
        }
        return clean;
    }
}
