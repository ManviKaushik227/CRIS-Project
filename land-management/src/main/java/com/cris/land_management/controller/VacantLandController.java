
package com.cris.land_management.controller;

import com.cris.land_management.dto.CreateVacantLandRequest;
import com.cris.land_management.dto.UpdateVacantLandRequest;
import com.cris.land_management.dto.UpdateVacantLandStatusRequest;
import com.cris.land_management.dto.VacantLandResponse;
import com.cris.land_management.service.VacantLandService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/vacant-lands")
public class VacantLandController {

    private final VacantLandService vacantLandService;

    public VacantLandController(VacantLandService vacantLandService) {
        this.vacantLandService = vacantLandService;
    }

    @PostMapping
    public ResponseEntity<VacantLandResponse> create(
            @Valid @RequestBody CreateVacantLandRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(vacantLandService.create(request));
    }

    @GetMapping
    public ResponseEntity<List<VacantLandResponse>> getAll() {
        return ResponseEntity.ok(vacantLandService.getAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<VacantLandResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(vacantLandService.getById(id));
    }

    @GetMapping("/by-land-asset/{landAssetId}")
    public ResponseEntity<VacantLandResponse> getByLandAssetId(
            @PathVariable Long landAssetId) {

        return ResponseEntity.ok(
                vacantLandService.getByLandAssetId(landAssetId)
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<VacantLandResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateVacantLandRequest request) {

        return ResponseEntity.ok(vacantLandService.update(id, request));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<VacantLandResponse> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateVacantLandStatusRequest request) {

        return ResponseEntity.ok(
                vacantLandService.updateStatus(id, request.getStatus())
        );
    }
}
