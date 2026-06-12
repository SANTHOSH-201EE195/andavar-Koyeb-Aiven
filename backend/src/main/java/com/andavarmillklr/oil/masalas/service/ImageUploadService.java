package com.andavarmillklr.oil.masalas.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.UUID;

/**
 * ImageUploadService - Handles saving product images.
 * Uses Cloudinary for cloud storage (required for Koyeb/Render deployments).
 * Falls back to local filesystem if Cloudinary is not configured.
 */
@Service
public class ImageUploadService {

    private final String UPLOAD_DIR = "product-images/";
    private final Cloudinary cloudinary;
    private final boolean isCloudinaryConfigured;

    public ImageUploadService(@Value("${cloudinary.url}") String cloudinaryUrl) {
        // Initialize Cloudinary if a real URL is provided
        if (cloudinaryUrl != null && !cloudinaryUrl.contains("my_key:my_secret")) {
            this.cloudinary = new Cloudinary(cloudinaryUrl);
            this.isCloudinaryConfigured = true;
            System.out.println("Cloudinary initialized successfully.");
        } else {
            this.cloudinary = null;
            this.isCloudinaryConfigured = false;
            System.out.println("Cloudinary NOT configured. Falling back to local storage.");
            // Local directory creation
            try {
                Path uploadPath = Paths.get(UPLOAD_DIR);
                if (!Files.exists(uploadPath)) {
                    Files.createDirectories(uploadPath);
                }
            } catch (IOException e) {
                System.err.println("Could not create upload directory: " + e.getMessage());
            }
        }
    }

    /**
     * Save an uploaded file to Cloudinary (or local filesystem).
     *
     * @param file The uploaded file
     * @return The URL path where the image can be accessed
     */
    public String uploadImage(MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            throw new RuntimeException("Failed to store empty file.");
        }

        if (isCloudinaryConfigured) {
            // Upload to Cloudinary
            Map uploadResult = cloudinary.uploader().upload(file.getBytes(), ObjectUtils.emptyMap());
            return uploadResult.get("secure_url").toString();
        } else {
            // Local Fallback
            String originalFilename = file.getOriginalFilename();
            if (originalFilename == null) {
                originalFilename = "image.png";
            }
            originalFilename = originalFilename.replaceAll("[^a-zA-Z0-9.-]", "_");
            String uniqueFilename = UUID.randomUUID().toString() + "_" + originalFilename;

            Path destinationFile = Paths.get(UPLOAD_DIR).resolve(Paths.get(uniqueFilename))
                    .normalize().toAbsolutePath();
            file.transferTo(destinationFile);
            return "/product-images/" + uniqueFilename;
        }
    }

    /**
     * Delete an image from Cloudinary (or local filesystem).
     *
     * @param imageUrl The URL path of the image
     */
    public void deleteImage(String imageUrl) {
        if (imageUrl == null) {
            return;
        }

        if (isCloudinaryConfigured && imageUrl.contains("cloudinary.com")) {
            try {
                // Extract public ID from Cloudinary URL
                // Example URL: https://res.cloudinary.com/cloudname/image/upload/v12345/public_id.png
                String[] parts = imageUrl.split("/");
                String filename = parts[parts.length - 1];
                String publicId = filename.substring(0, filename.lastIndexOf('.'));
                
                cloudinary.uploader().destroy(publicId, ObjectUtils.emptyMap());
            } catch (IOException e) {
                System.err.println("Failed to delete image from Cloudinary: " + e.getMessage());
            }
        } else if (imageUrl.startsWith("/product-images/")) {
            // Local Deletion
            try {
                String filename = imageUrl.substring("/product-images/".length());
                Path fileToDelete = Paths.get(UPLOAD_DIR).resolve(filename).normalize().toAbsolutePath();
                Files.deleteIfExists(fileToDelete);
            } catch (IOException e) {
                System.err.println("Failed to delete local image: " + e.getMessage());
            }
        }
    }
}
