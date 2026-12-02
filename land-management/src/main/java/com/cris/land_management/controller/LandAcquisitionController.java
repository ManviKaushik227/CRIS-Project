
package com.cris.land_management.controller;

import com.cris.land_management.dto.*;
import com.cris.land_management.service.LandAcquisitionService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/land-acquisitions")
public class LandAcquisitionController {

    private final LandAcquisitionService service;

    public LandAcquisitionController(
            LandAcquisitionService service) {
        this.service = service;
    }

    // CREATE
    @PostMapping
    public ResponseEntity<LandAcquisitionResponse> create(
            @Valid @RequestBody CreateLandAcquisitionRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(service.create(request));
    }

    // GET ALL
    @GetMapping
    public ResponseEntity<List<LandAcquisitionResponse>> getAll() {
        return ResponseEntity.ok(service.getAll());
    }

    // GET BY ID
    @GetMapping("/{id}")
    public ResponseEntity<LandAcquisitionResponse> getById(
            @PathVariable Long id) {

        return ResponseEntity.ok(service.getById(id));
    }

    // UPDATE
    @PutMapping("/{id}")
    public ResponseEntity<LandAcquisitionResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateLandAcquisitionRequest request) {

        return ResponseEntity.ok(service.update(id, request));
    }

    // UPDATE STATUS
    @PatchMapping("/{id}/status")
    public ResponseEntity<LandAcquisitionResponse> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateLandAcquisitionStatusRequest request) {

        return ResponseEntity.ok(service.updateStatus(id, request));
    }
}
