package com.cris.land_management.service;

/** An LSPS report error carrying an HTTP status and a message that is safe to show the user. */
public class LspsReportException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int status;

    public LspsReportException(int status, String userMessage) {
        super(userMessage);
        this.status = status;
    }

    public LspsReportException(int status, String userMessage, Throwable cause) {
        super(userMessage, cause);
        this.status = status;
    }

    public int getStatus() {
        return status;
    }
}
