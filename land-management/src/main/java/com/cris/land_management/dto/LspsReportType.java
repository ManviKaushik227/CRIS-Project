package com.cris.land_management.dto;

import com.cris.land_management.service.LspsReportException;

import java.util.List;

/** The four LSPS reports. Add a filter name to a report's list if the LSPS API supports it. */
public enum LspsReportType {

    APPLICATION_TIMELINE("application-timeline", "Application Progress & Timeline Report",
            "api/lsp/applnTimeline/pvtsdg", "Application_Progress_Timeline_Report",
            List.of("applnid"), List.of("applnid")),

    RAISED_BILLS("raised-bills", "Raised Installment Bills Report",
            "api/lsp/raisedBills/pvtsdg", "Raised_Installment_Bills_Report",
            List.of(), List.of()),

    BILLS_DUE("bills-due", "Installment Bills Due Report",
            "api/lsp/billsDue/pvtsdg", "Installment_Bills_Due_Report",
            List.of(), List.of()),

    AGREEMENTS_DUE("agreements-due", "Agreements Due for Renewal Report",
            "api/lsp/agmtDue/pvtsdg", "Agreements_Due_For_Renewal_Report",
            List.of(), List.of());

    private final String key;
    private final String title;
    private final String path;
    private final String fileBaseName;
    private final List<String> allowedParams;
    private final List<String> requiredParams;

    LspsReportType(String key, String title, String path, String fileBaseName,
                   List<String> allowedParams, List<String> requiredParams) {
        this.key = key;
        this.title = title;
        this.path = path;
        this.fileBaseName = fileBaseName;
        this.allowedParams = allowedParams;
        this.requiredParams = requiredParams;
    }

    public String getKey() { return key; }
    public String getTitle() { return title; }
    public String getPath() { return path; }
    public String getFileBaseName() { return fileBaseName; }
    public List<String> getAllowedParams() { return allowedParams; }
    public List<String> getRequiredParams() { return requiredParams; }

    public static LspsReportType fromKey(String key) {
        for (LspsReportType t : values()) {
            if (t.key.equalsIgnoreCase(key)) {
                return t;
            }
        }
        throw new LspsReportException(404, "Report not found.");
    }
}
