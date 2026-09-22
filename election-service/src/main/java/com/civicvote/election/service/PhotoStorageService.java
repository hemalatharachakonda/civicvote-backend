package com.civicvote.election.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/**
 * Stores candidate photos on local disk under app.upload-dir, and builds
 * a full URL (through the Gateway) that the frontend can put straight
 * into an <img src="..."> with no further changes needed.
 *
 * This is a simple local-disk approach suitable for a single-instance
 * dev/demo deployment. It is NOT suitable for a multi-instance production
 * deployment (each instance would have its own disk) - a real deployment
 * would use shared/cloud storage (e.g. S3) instead.
 */
@Service
public class PhotoStorageService {

    @Value("${app.upload-dir}")
    private String uploadDir;

    @Value("${app.public-base-url}")
    private String publicBaseUrl;

    public String storeAndGetUrl(MultipartFile file) {
        try {
            Path dir = Paths.get(uploadDir);
            Files.createDirectories(dir);

            String original = file.getOriginalFilename();
            String extension = "";
            if (original != null && original.contains(".")) {
                extension = original.substring(original.lastIndexOf("."));
            }
            String filename = UUID.randomUUID() + extension;

            Path target = dir.resolve(filename);
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

            return publicBaseUrl + "/elections/photos/" + filename;
        } catch (IOException e) {
            throw new RuntimeException("Failed to store photo: " + e.getMessage());
        }
    }

    public byte[] readPhoto(String filename) {
        try {
            Path path = Paths.get(uploadDir).resolve(filename);
            if (!Files.exists(path)) {
                throw new RuntimeException("Photo not found");
            }
            return Files.readAllBytes(path);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read photo: " + e.getMessage());
        }
    }

    public String guessContentType(String filename) {
        String lower = filename.toLowerCase();
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".gif")) return "image/gif";
        if (lower.endsWith(".webp")) return "image/webp";
        return "image/jpeg";
    }
}
