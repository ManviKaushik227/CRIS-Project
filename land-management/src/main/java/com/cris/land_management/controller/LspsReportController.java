package com.cris.land_management.controller;

import com.cris.land_management.dto.LspsReportType;
import com.cris.land_management.dto.ReportTable;
import com.cris.land_management.service.LspsExcelGenerator;
import com.cris.land_management.service.LspsPdfGenerator;
import com.cris.land_management.service.LspsReportService;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Reports menu + the three actions per report (view / excel / pdf). Each action calls the LSPS API
 * again; the browser never sees the API key and nothing is saved.
 */
@RestController
@RequestMapping("/api/lsps-reports")
public class LspsReportController {

    private static final MediaType XLSX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final LspsReportService service;
    private final LspsExcelGenerator excel;
    private final LspsPdfGenerator pdf;

    public LspsReportController(LspsReportService service, LspsExcelGenerator excel, LspsPdfGenerator pdf) {
        this.service = service;
        this.excel = excel;
        this.pdf = pdf;
    }

    /** Reports menu. */
    @GetMapping
    public List<Map<String, Object>> menu() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (LspsReportType t : LspsReportType.values()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("key", t.getKey());
            m.put("title", t.getTitle());
            m.put("filters", t.getAllowedParams());
            m.put("requiredFilters", t.getRequiredParams());
            out.add(m);
        }
        return out;
    }

    /** View Report: columns + rows as JSON for the table. */
    @GetMapping("/{key}")
    public Map<String, Object> view(@PathVariable String key, @RequestParam Map<String, String> params) {
        LspsReportType type = LspsReportType.fromKey(key);
        ReportTable table = service.fetch(type, params);

        List<Map<String, String>> columns = new ArrayList<>();
        for (String c : table.getColumns()) {
            Map<String, String> col = new LinkedHashMap<>();
            col.put("key", c);
            col.put("label", ReportTable.label(c));
            columns.add(col);
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("title", type.getTitle());
        body.put("count", table.getRows().size());
        body.put("message", table.isEmpty() ? "No records found." : null);
        body.put("columns", columns);
        body.put("rows", table.getRows());
        return body;
    }

    /** Generate Excel: calls the API again. */
    @GetMapping("/{key}/excel")
    public ResponseEntity<byte[]> excel(@PathVariable String key, @RequestParam Map<String, String> params) {
        LspsReportType type = LspsReportType.fromKey(key);
        ReportTable table = service.fetch(type, params);
        return download(excel.generate(type.getTitle(), table), type.getFileBaseName() + ".xlsx", XLSX);
    }

    /** Generate PDF: calls the API again. */
    @GetMapping("/{key}/pdf")
    public ResponseEntity<byte[]> pdf(@PathVariable String key, @RequestParam Map<String, String> params) {
        LspsReportType type = LspsReportType.fromKey(key);
        ReportTable table = service.fetch(type, params);
        return download(pdf.generate(type.getTitle(), table), type.getFileBaseName() + ".pdf", MediaType.APPLICATION_PDF);
    }

    private ResponseEntity<byte[]> download(byte[] bytes, String filename, MediaType type) {
        return ResponseEntity.ok()
                .contentType(type)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(filename, StandardCharsets.UTF_8).build().toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(bytes);
    }
}
