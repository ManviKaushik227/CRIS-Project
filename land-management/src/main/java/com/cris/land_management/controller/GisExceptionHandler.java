package com.cris.land_management.controller;

import com.cris.land_management.service.GisException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Turns GIS errors into a clear JSON message, for the GIS controllers only:
 * { "status": 400, "message": "..." }.
 * Other modules keep their current error behaviour.
 */
@RestControllerAdvice(assignableTypes = {BoundaryController.class, GisController.class})
public class GisExceptionHandler {

    @ExceptionHandler(GisException.class)
    public ResponseEntity<Map<String, Object>> handle(GisException e) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", e.getStatus());
        body.put("message", e.getMessage());
        return ResponseEntity.status(e.getStatus()).contentType(MediaType.APPLICATION_JSON).body(body);
    }
}
