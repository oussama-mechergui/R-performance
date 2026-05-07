package com.example.SpringBoot.controllers;

import com.example.SpringBoot.repositories.AdminRepo;
import com.example.SpringBoot.repositories.AthleteRepo;
import com.example.SpringBoot.repositories.CoachRepo;
import com.example.SpringBoot.repositories.StaffMedicalRepo;
import com.example.SpringBoot.repositories.SeanceEntrainementRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/public")
@CrossOrigin(origins = "http://localhost:4200", maxAge = 3600, allowCredentials = "true")
public class PublicController {

    @Autowired
    private AthleteRepo athleteRepository;

    @Autowired
    private CoachRepo coachRepository;

    @Autowired
    private StaffMedicalRepo staffRepository;

    @Autowired
    private AdminRepo adminRepository;

    @Autowired(required = false)
    private SeanceEntrainementRepo seanceRepository;

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Long>> getPublicStats() {
        Map<String, Long> stats = new HashMap<>();

        try {
            long athletes = athleteRepository.count();
            long coaches = coachRepository.count();
            long staff = staffRepository.count();
            long admins = adminRepository.count();

            stats.put("totalAthletes", athletes);
            stats.put("totalCoaches", coaches);
            stats.put("totalStaff", staff);
            stats.put("totalAdmins", admins);
            stats.put("totalUsers", athletes + coaches + staff + admins);

            // Add sessions count if repository exists
            if (seanceRepository != null) {
                stats.put("totalSessions", seanceRepository.count());
            } else {
                stats.put("totalSessions", 1247L); // Default value
            }

            return ResponseEntity.ok(stats);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(stats);
        }
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        Map<String, String> response = new HashMap<>();
        response.put("status", "OK");
        response.put("message", "Public API is working");
        response.put("timestamp", String.valueOf(System.currentTimeMillis()));
        return ResponseEntity.ok(response);
    }
}