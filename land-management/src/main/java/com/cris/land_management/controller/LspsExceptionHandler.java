package com.cris.land_management.controller;

import com.cris.land_management.service.LspsReportException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

/** Only for the LSPS controller: clean JSON { status, message }, never a stack trace or the key. */
@RestControllerAdvice(assignableTypes = LspsReportController.class)
public class LspsExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(LspsExceptionHandler.class);

    @ExceptionHandler(LspsReportException.class)
    public ResponseEntity<Map<String, Object>> handle(LspsReportException e) {
        return body(e.getStatus(), e.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleOther(Exception e) {
        log.error("Unexpected LSPS report error: {}", e.getClass().getSimpleName());
        return body(500, "Unable to process the report data at present.");
    }

    private ResponseEntity<Map<String, Object>> body(int status, String message) {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("status", status);
        b.put("message", message);
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(b);
    }
}
