// EmailController.java
package com.example.SpringBoot.controllers;

import com.example.SpringBoot.services.EmailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/email")
public class EmailController {

    @Autowired
    private EmailService emailService;

    @PostMapping("/send-seances-plan/{athleteId}")
    @PreAuthorize("hasRole('COACH') or hasRole('ADMIN')")
    public ResponseEntity<?> sendSeancesPlan(
            @PathVariable String athleteId,
            @RequestParam String coachName,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") Date startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") Date endDate) {

        try {
            System.out.println("=== EmailController.sendSeancesPlan ===");
            System.out.println("Athlete ID: " + athleteId);
            System.out.println("Coach Name: " + coachName);
            System.out.println("Start Date: " + startDate);
            System.out.println("End Date: " + endDate);

            emailService.sendSeancesPlanAsPDF(athleteId, coachName, startDate, endDate);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Le planning a été envoyé avec succès par email");

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.err.println("Error in sendSeancesPlan: " + e.getMessage());
            e.printStackTrace();

            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Erreur lors de l'envoi: " + e.getMessage());

            return ResponseEntity.status(500).body(response);
        }
    }
}