
package com.cris.land_management.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.UUID;

@Service
public class DocumentStorageService {

    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024;

    private final Path storageDirectory;

    public DocumentStorageService(
            @Value("${app.document.storage-dir:uploads/documents}")
            String storageDirectory) {

        this.storageDirectory = Paths.get(storageDirectory)
                .toAbsolutePath()
                .normalize();

        try {
            Files.createDirectories(this.storageDirectory);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Could not initialize document storage", e);
        }
    }

    public StoredFile store(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Please select a file");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "File size cannot exceed 10 MB");
        }

        String originalName = file.getOriginalFilename();

        if (originalName == null || originalName.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid file name");
        }

        // Remove any directory information supplied in the filename.
        originalName = originalName.replace('\\', '/');
        originalName = originalName.substring(
                originalName.lastIndexOf('/') + 1);

        String extension = getExtension(originalName);

        String expectedContentType = switch (extension) {
            case "pdf" -> "application/pdf";
            case "jpg", "jpeg" -> "image/jpeg";
            case "png" -> "image/png";
            default -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only PDF, JPG, JPEG and PNG files are allowed");
        };

        String suppliedContentType = file.getContentType();

        if (suppliedContentType != null
                && !suppliedContentType.equalsIgnoreCase(expectedContentType)
                && !suppliedContentType.equalsIgnoreCase("application/octet-stream")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "File content type does not match its extension");
        }

        // Basic file signature validation.
        validateFileSignature(file, extension);

        String storedFileName = UUID.randomUUID() + "." + extension;

        Path target = storageDirectory.resolve(storedFileName).normalize();

        if (!target.startsWith(storageDirectory)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid file path");
        }

        try (InputStream inputStream = file.getInputStream()) {
            Files.copy(inputStream, target,
                    StandardCopyOption.REPLACE_EXISTING);

            return new StoredFile(
                    originalName,
                    storedFileName,
                    target.toString(),
                    expectedContentType,
                    file.getSize()
            );

        } catch (IOException e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to store document");
        }
    }

    public Resource load(String storedFileName) {

        Path filePath = storageDirectory
                .resolve(storedFileName)
                .normalize();

        if (!filePath.startsWith(storageDirectory)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid file path");
        }

        try {
            Resource resource = new UrlResource(filePath.toUri());

            if (!resource.exists() || !resource.isReadable()) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Document file not found");
            }

            return resource;

        } catch (IOException e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to read document");
        }
    }

    public void delete(String storedFileName) {

        Path filePath = storageDirectory
                .resolve(storedFileName)
                .normalize();

        if (!filePath.startsWith(storageDirectory)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid file path");
        }

        try {
            Files.deleteIfExists(filePath);
        } catch (IOException e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to delete document file");
        }
    }

    private String getExtension(String fileName) {

        int dotIndex = fileName.lastIndexOf('.');

        if (dotIndex < 0 || dotIndex == fileName.length() - 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "File extension is missing");
        }

        return fileName.substring(dotIndex + 1)
                .toLowerCase(Locale.ROOT);
    }

    private void validateFileSignature(
            MultipartFile file, String extension) {

        try {
            byte[] header = file.getBytes();

            boolean valid = switch (extension) {
                case "pdf" ->
                        header.length >= 5
                                && header[0] == '%'
                                && header[1] == 'P'
                                && header[2] == 'D'
                                && header[3] == 'F'
                                && header[4] == '-';

                case "jpg", "jpeg" ->
                        header.length >= 3
                                && (header[0] & 0xFF) == 0xFF
                                && (header[1] & 0xFF) == 0xD8
                                && (header[2] & 0xFF) == 0xFF;

                case "png" ->
                        header.length >= 8
                                && (header[0] & 0xFF) == 0x89
                                && header[1] == 'P'
                                && header[2] == 'N'
                                && header[3] == 'G';

                default -> false;
            };

            if (!valid) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "File content is not a valid " + extension.toUpperCase() + " file");
            }

        } catch (IOException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Unable to validate uploaded file");
        }
    }

    public record StoredFile(
            String originalFileName,
            String storedFileName,
            String filePath,
            String contentType,
            Long fileSize
    ) {}
}
