package com.example.SpringBoot.controllers;

import com.example.SpringBoot.entities.UserEntity;
import com.example.SpringBoot.services.CloudinaryService;
import com.example.SpringBoot.serviceImplement.UserImplement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/documents")
@CrossOrigin(origins = "http://localhost:4200", allowCredentials = "true", allowedHeaders = "*")
public class DocumentController {

    @Autowired
    private CloudinaryService cloudinaryService;

    @Autowired
    private UserImplement userService;

    @PostMapping("/upload/{userId}")
    public ResponseEntity<?> uploadDocument(
            @PathVariable String userId,
            @RequestParam("file") MultipartFile file) {

        try {
            System.out.println("Uploading document for user: " + userId);
            System.out.println("File name: " + file.getOriginalFilename() + ", size: " + file.getSize());

            // Check if file is PDF
            if (!file.getContentType().equals("application/pdf")) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "Only PDF files are allowed. Received: " + file.getContentType()));
            }

            // Check file size (max 10MB)
            if (file.getSize() > 10 * 1024 * 1024) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "File size must be less than 10MB"));
            }

            UserEntity user = userService.getUserById(userId);

            // Upload to Cloudinary
            Map uploadResult = cloudinaryService.uploadDocument(file, userId, user.getRole());
            String documentUrl = (String) uploadResult.get("secure_url");
            String publicId = (String) uploadResult.get("public_id");

            System.out.println("Document uploaded to Cloudinary");
            System.out.println("Document URL: " + documentUrl);

            // Update user document info in users collection
            UserEntity updatedUser = userService.updateUserDocument(
                    userId, documentUrl, publicId, file.getOriginalFilename());

            Map<String, Object> response = new HashMap<>();
            response.put("message", "Document uploaded successfully");
            response.put("documentUrl", documentUrl);
            response.put("documentName", file.getOriginalFilename());
            response.put("user", updatedUser);

            return ResponseEntity.ok(response);

        } catch (IOException e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Error uploading document: " + e.getMessage()));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Server error: " + e.getMessage()));
        }
    }

    @GetMapping("/view/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> viewDocument(@PathVariable String userId) {
        try {
            UserEntity user = userService.getUserById(userId);
            String documentUrl = user.getDocumentUrl();

            if (documentUrl == null || documentUrl.isEmpty()) {
                return ResponseEntity.notFound().build();
            }

            System.out.println("Viewing document for user: " + userId);
            System.out.println("Document URL: " + documentUrl);

            HttpHeaders headers = new HttpHeaders();
            headers.add("Location", documentUrl);
            return new ResponseEntity<>(headers, HttpStatus.FOUND);

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Error viewing document: " + e.getMessage()));
        }
    }

    @GetMapping("/download/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> downloadDocument(@PathVariable String userId) {
        try {
            UserEntity user = userService.getUserById(userId);
            String documentUrl = user.getDocumentUrl();

            if (documentUrl == null || documentUrl.isEmpty()) {
                return ResponseEntity.notFound().build();
            }

            HttpHeaders headers = new HttpHeaders();
            headers.add("Location", documentUrl);
            return new ResponseEntity<>(headers, HttpStatus.FOUND);

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Error downloading document: " + e.getMessage()));
        }
    }

    @GetMapping("/info/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> getDocumentInfo(@PathVariable String userId) {
        try {
            Map<String, Object> documentInfo = userService.getUserDocument(userId);

            if (documentInfo.get("documentUrl") == null) {
                return ResponseEntity.ok(Map.of(
                        "exists", false,
                        "message", "No document found for this user"
                ));
            }

            documentInfo.put("exists", true);
            return ResponseEntity.ok(documentInfo);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Error fetching document info: " + e.getMessage()));
        }
    }

    @DeleteMapping("/delete/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> deleteDocument(@PathVariable String userId) {
        try {
            UserEntity user = userService.getUserById(userId);
            String publicId = user.getDocumentPublicId();

            if (publicId != null && !publicId.isEmpty()) {
                cloudinaryService.deleteDocument(publicId);
                userService.updateUserDocument(userId, null, null, null);
            }

            return ResponseEntity.ok(Map.of("message", "Document deleted successfully"));

        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Error deleting document from Cloudinary: " + e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Error deleting document: " + e.getMessage()));
        }
    }

    @PostMapping("/verify/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> verifyDocument(
            @PathVariable String userId,
            @RequestParam boolean verified) {

        try {
            UserEntity user = userService.getUserById(userId);
            user.setDocumentVerified(verified);
            userService.updateUser(userId, user);

            return ResponseEntity.ok(Map.of(
                    "message", verified ? "Document verified successfully" : "Document verification removed",
                    "verified", verified
            ));

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Error verifying document: " + e.getMessage()));
        }
    }
}