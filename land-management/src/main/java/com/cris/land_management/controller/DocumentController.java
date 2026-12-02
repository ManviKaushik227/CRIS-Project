package com.cris.land_management.controller;

import com.cris.land_management.dto.DocumentDownloadResponse;
import com.cris.land_management.dto.DocumentResponse;
import com.cris.land_management.service.DocumentService;

import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DocumentResponse> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam("documentName") String documentName,
            @RequestParam("documentType") String documentType,
            @RequestParam(value = "landAssetId", required = false) Long landAssetId,
            @RequestParam(value = "landAcquisitionId", required = false) Long landAcquisitionId,
            @RequestParam(value = "encroachmentId", required = false) Long encroachmentId,
            @RequestParam(value = "wayleaveId", required = false) Long wayleaveId,
            Authentication authentication) {

        DocumentResponse response = documentService.upload(
                file,
                documentName,
                documentType,
                landAssetId,
                landAcquisitionId,
                encroachmentId,
                wayleaveId,
                authentication.getName()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<DocumentResponse>> getAll(
            @RequestParam(required = false) String documentType,
            @RequestParam(required = false) Long landAssetId,
            @RequestParam(required = false) Long landAcquisitionId,
            @RequestParam(required = false) Long encroachmentId,
            @RequestParam(required = false) Long wayleaveId) {

        return ResponseEntity.ok(
                documentService.getAll(
                        documentType,
                        landAssetId,
                        landAcquisitionId,
                        encroachmentId,
                        wayleaveId
                )
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<DocumentResponse> getById(
            @PathVariable Long id) {

        return ResponseEntity.ok(documentService.getById(id));
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(
            @PathVariable Long id) {

        DocumentDownloadResponse download =
                documentService.download(id);

        ContentDisposition contentDisposition =
                ContentDisposition.attachment()
                        .filename(
                                download.originalFileName(),
                                StandardCharsets.UTF_8)
                        .build();

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(
                        download.contentType()))
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        contentDisposition.toString())
                .body(download.resource());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable Long id) {

        documentService.delete(id);

        return ResponseEntity.noContent().build();
    }
}