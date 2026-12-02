package com.cris.land_management.controller;

import com.cris.land_management.dto.*;
import com.cris.land_management.service.WayleaveService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/wayleaves")
public class WayleaveController {

    private final WayleaveService wayleaveService;

    public WayleaveController(WayleaveService wayleaveService) {
        this.wayleaveService = wayleaveService;
    }

    @PostMapping
    public ResponseEntity<WayleaveResponse> create(@Valid @RequestBody WayleaveRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(wayleaveService.create(request));
    }

    @GetMapping
    public List<WayleaveResponse> list(
            @RequestParam(required = false) Long landAssetId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String wayleaveType) {
        return wayleaveService.list(landAssetId, status, wayleaveType);
    }

    @GetMapping("/expiring")
    public List<WayleaveResponse> expiring(@RequestParam(defaultValue = "30") int days) {
        return wayleaveService.expiringWithin(days);
    }

    @GetMapping("/{id}")
    public WayleaveResponse get(@PathVariable Long id) {
        return wayleaveService.get(id);
    }

    @PutMapping("/{id}")
    public WayleaveResponse update(@PathVariable Long id,
                                   @Valid @RequestBody WayleaveRequest request) {
        return wayleaveService.update(id, request);
    }

    @PatchMapping("/{id}/status")
    public WayleaveResponse updateStatus(@PathVariable Long id,
                                         @Valid @RequestBody WayleaveStatusRequest request) {
        return wayleaveService.updateStatus(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        wayleaveService.delete(id);
        return ResponseEntity.noContent().build();
    }
}