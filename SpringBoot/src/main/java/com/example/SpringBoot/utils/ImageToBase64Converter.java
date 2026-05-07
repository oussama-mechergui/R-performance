package com.example.SpringBoot.utils;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Base64;

public class ImageToBase64Converter {
    public static void main(String[] args) {
        try {
            // Update this path to match your actual image location
            String imagePath = "src/main/resources/static/images/iconlogin0.png";
            byte[] fileContent = Files.readAllBytes(Paths.get(imagePath));
            String base64 = Base64.getEncoder().encodeToString(fileContent);
            System.out.println("=====================================");
            System.out.println("Copy this Base64 string:");
            System.out.println("=====================================");
            System.out.println(base64);
            System.out.println("=====================================");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}