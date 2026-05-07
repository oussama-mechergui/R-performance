package com.example.SpringBoot.services;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;
import java.util.HashMap;

@Service
public class CloudinaryService {

    @Autowired
    private Cloudinary cloudinary;

    public Map uploadDocument(MultipartFile file, String userId, String userRole) throws IOException {
        try {
            System.out.println("Starting Cloudinary PDF upload...");
            System.out.println("File name: " + file.getOriginalFilename());
            System.out.println("File size: " + file.getSize());
            System.out.println("File content type: " + file.getContentType());

            // Check if file is PDF
            if (!file.getContentType().equals("application/pdf")) {
                throw new IOException("File must be a PDF. Content type: " + file.getContentType());
            }

            Map params = ObjectUtils.asMap(
                    "resource_type", "image",
                    "format", "pdf",
                    "folder", "user_documents/" + userRole.toLowerCase(),
                    "public_id", userId + "_doc_" + System.currentTimeMillis(),
                    "tags", userId + "," + userRole,
                    "overwrite", true,
                    "type", "upload",
                    "access_mode", "public"
            );

            Map uploadResult = cloudinary.uploader().upload(file.getBytes(), params);

            System.out.println("Document upload successful!");
            System.out.println("URL: " + uploadResult.get("secure_url"));

            return uploadResult;

        } catch (Exception e) {
            System.err.println("Cloudinary upload error: " + e.getMessage());
            e.printStackTrace();
            throw new IOException("Failed to upload to Cloudinary: " + e.getMessage(), e);
        }
    }

    public Map uploadProfileImage(MultipartFile file, String userId, String userRole) throws IOException {
        try {
            System.out.println("Starting Cloudinary profile image upload...");
            System.out.println("File name: " + file.getOriginalFilename());
            System.out.println("File size: " + file.getSize());
            System.out.println("File content type: " + file.getContentType());

            // Check if file is an image
            if (!file.getContentType().startsWith("image/")) {
                throw new IOException("File must be an image. Content type: " + file.getContentType());
            }

            // Create transformation as a map, not an array
            Map<String, Object> params = new HashMap<>();
            params.put("resource_type", "image");
            params.put("folder", "profile_images/" + userRole.toLowerCase());
            params.put("public_id", userId + "_profile_" + System.currentTimeMillis());
            params.put("tags", userId + "," + userRole);
            params.put("overwrite", true);
            params.put("type", "upload");
            params.put("access_mode", "public");

            // Add transformation as a string or map
            params.put("transformation", "w_300,h_300,c_fill");

            // Alternative: using ObjectUtils
            Map uploadResult = cloudinary.uploader().upload(file.getBytes(), params);

            System.out.println("Profile image upload successful!");
            System.out.println("URL: " + uploadResult.get("secure_url"));

            return uploadResult;

        } catch (Exception e) {
            System.err.println("Cloudinary upload error: " + e.getMessage());
            e.printStackTrace();
            throw new IOException("Failed to upload to Cloudinary: " + e.getMessage(), e);
        }
    }

    public Map deleteDocument(String publicId) throws IOException {
        try {
            Map result = cloudinary.uploader().destroy(publicId,
                    ObjectUtils.asMap("resource_type", "image"));
            return result;
        } catch (Exception e) {
            throw new IOException("Failed to delete from Cloudinary: " + e.getMessage(), e);
        }
    }

    public Map deleteImage(String publicId) throws IOException {
        try {
            Map result = cloudinary.uploader().destroy(publicId,
                    ObjectUtils.asMap("resource_type", "image"));
            return result;
        } catch (Exception e) {
            throw new IOException("Failed to delete from Cloudinary: " + e.getMessage(), e);
        }
    }
}