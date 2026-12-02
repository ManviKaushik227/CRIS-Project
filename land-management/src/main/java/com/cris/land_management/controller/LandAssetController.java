
package com.cris.land_management.controller;

import com.cris.land_management.dto.CreateLandAssetRequest;
import com.cris.land_management.dto.LandAssetResponse;
import com.cris.land_management.dto.UpdateLandAssetStatusRequest;
import com.cris.land_management.service.LandAssetService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/land-assets")
public class LandAssetController {

    private final LandAssetService landAssetService;

    public LandAssetController(LandAssetService landAssetService) {
        this.landAssetService = landAssetService;
    }

    // Create land asset
    @PostMapping
    public ResponseEntity<LandAssetResponse> createLandAsset(
            @Valid @RequestBody CreateLandAssetRequest request) {

        LandAssetResponse response =
                landAssetService.createLandAsset(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Get all land assets
    @GetMapping
    public ResponseEntity<List<LandAssetResponse>> getAllLandAssets() {

        return ResponseEntity.ok(
                landAssetService.getAllLandAssets()
        );
    }

    // Get land asset by ID
    @GetMapping("/{id}")
    public ResponseEntity<LandAssetResponse> getLandAssetById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                landAssetService.getLandAssetById(id)
        );
    }

    // Update land asset
    @PutMapping("/{id}")
    public ResponseEntity<LandAssetResponse> updateLandAsset(
            @PathVariable Long id,
            @Valid @RequestBody CreateLandAssetRequest request) {

        return ResponseEntity.ok(
                landAssetService.updateLandAsset(id, request)
        );
    }

    // Change land asset status
    @PatchMapping("/{id}/status")
    public ResponseEntity<LandAssetResponse> updateLandAssetStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateLandAssetStatusRequest request) {

        return ResponseEntity.ok(
                landAssetService.updateLandAssetStatus(
                        id, request.getStatus()
                )
        );
    }
}
