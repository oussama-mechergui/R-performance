package com.example.SpringBoot.controllers;

import com.example.SpringBoot.entities.UserEntity;
import com.example.SpringBoot.services.CloudinaryService;
import com.example.SpringBoot.serviceImplement.UserImplement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/profile-image")
public class ProfileImageController {

    @Autowired
    private CloudinaryService cloudinaryService;

    @Autowired
    private UserImplement userService;

    // Upload public pour l'inscription (sans authentification)
    @PostMapping("/upload/{userId}")
    public ResponseEntity<?> uploadProfileImagePublic(
            @PathVariable String userId,
            @RequestParam("file") MultipartFile file) {
        return uploadProfileImage(userId, file);
    }

    // Upload avec authentification (pour les utilisateurs connectés)
    @PostMapping("/upload-auth/{userId}")
    @PreAuthorize("hasRole('ADMIN') or #userId == authentication.principal.id")
    public ResponseEntity<?> uploadProfileImageAuth(
            @PathVariable String userId,
            @RequestParam("file") MultipartFile file) {
        return uploadProfileImage(userId, file);
    }

    private ResponseEntity<?> uploadProfileImage(String userId, MultipartFile file) {
        try {
            System.out.println("Uploading profile image for user: " + userId);

            // Check if file is an image
            if (!file.getContentType().startsWith("image/")) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "Only image files are allowed. Received: " + file.getContentType()));
            }

            // Check file size (max 5MB)
            if (file.getSize() > 5 * 1024 * 1024) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "Image size must be less than 5MB"));
            }

            UserEntity user = userService.getUserById(userId);

            // Upload to Cloudinary
            Map uploadResult = cloudinaryService.uploadProfileImage(file, userId, user.getRole());
            String imageUrl = (String) uploadResult.get("secure_url");
            String publicId = (String) uploadResult.get("public_id");

            System.out.println("Profile image uploaded to Cloudinary");
            System.out.println("Image URL: " + imageUrl);

            // Update user profile image
            UserEntity updatedUser = userService.updateUserProfileImage(userId, imageUrl, publicId);

            Map<String, Object> response = new HashMap<>();
            response.put("message", "Profile image uploaded successfully");
            response.put("imageUrl", imageUrl);
            response.put("user", updatedUser);

            return ResponseEntity.ok(response);

        } catch (IOException e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Error uploading profile image: " + e.getMessage()));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Server error: " + e.getMessage()));
        }
    }

    @DeleteMapping("/delete/{userId}")
    @PreAuthorize("hasRole('ADMIN') or #userId == authentication.principal.id")
    public ResponseEntity<?> deleteProfileImage(@PathVariable String userId) {
        try {
            UserEntity user = userService.getUserById(userId);
            String publicId = user.getImagePublicId();

            if (publicId != null && !publicId.isEmpty()) {
                cloudinaryService.deleteImage(publicId);
                userService.updateUserProfileImage(userId, null, null);
            }

            return ResponseEntity.ok(Map.of("message", "Profile image deleted successfully"));

        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Error deleting profile image: " + e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Error deleting profile image: " + e.getMessage()));
        }
    }
}