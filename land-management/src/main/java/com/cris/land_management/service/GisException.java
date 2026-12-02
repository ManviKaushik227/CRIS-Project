package com.cris.land_management.service;

/**
 * An error the GIS module wants to show the caller as a clear message, with its own HTTP status.
 * GisExceptionHandler turns it into a JSON body: { "status": 400, "message": "..." }.
 */
public class GisException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int status;

    public GisException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int getStatus() {
        return status;
    }
}
