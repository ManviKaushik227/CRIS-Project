
package com.cris.land_management.controller;

import com.cris.land_management.dto.CreateEncroachmentRequest;
import com.cris.land_management.dto.EncroachmentResponse;
import com.cris.land_management.dto.UpdateEncroachmentStatusRequest;
import com.cris.land_management.service.EncroachmentService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/encroachments")
public class EncroachmentController {

    private final EncroachmentService encroachmentService;

    public EncroachmentController(
            EncroachmentService encroachmentService) {
        this.encroachmentService = encroachmentService;
    }

    // Create encroachment
    @PostMapping
    public ResponseEntity<EncroachmentResponse> createEncroachment(
            @Valid @RequestBody CreateEncroachmentRequest request) {

        EncroachmentResponse response =
                encroachmentService.createEncroachment(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Get all encroachments
    @GetMapping
    public ResponseEntity<List<EncroachmentResponse>>
    getAllEncroachments() {

        return ResponseEntity.ok(
                encroachmentService.getAllEncroachments()
        );
    }

    // Get encroachment by ID
    @GetMapping("/{id}")
    public ResponseEntity<EncroachmentResponse> getById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                encroachmentService.getEncroachmentById(id)
        );
    }

    // Get encroachments belonging to a land asset
    @GetMapping("/by-land-asset/{landAssetId}")
    public ResponseEntity<List<EncroachmentResponse>>
    getByLandAssetId(@PathVariable Long landAssetId) {

        return ResponseEntity.ok(
                encroachmentService.getByLandAssetId(landAssetId)
        );
    }

    // Update encroachment details
    @PutMapping("/{id}")
    public ResponseEntity<EncroachmentResponse> updateEncroachment(
            @PathVariable Long id,
            @Valid @RequestBody CreateEncroachmentRequest request) {

        return ResponseEntity.ok(
                encroachmentService.updateEncroachment(id, request)
        );
    }

    // Update encroachment status
    @PatchMapping("/{id}/status")
    public ResponseEntity<EncroachmentResponse> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateEncroachmentStatusRequest request) {

        return ResponseEntity.ok(
                encroachmentService.updateStatus(
                        id, request.getStatus()
                )
        );
    }
}
