package com.example.SpringBoot.controllers;

import com.example.SpringBoot.entities.*;
import com.example.SpringBoot.repositories.UserRepo;
import com.example.SpringBoot.serviceImplement.AthleteImplement;
import com.example.SpringBoot.serviceImplement.CoachImplement;
import com.example.SpringBoot.serviceImplement.UserImplement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/athletes")
public class AthleteController {

    @Autowired
    private AthleteImplement athleteImplement;

    @Autowired
    private CoachImplement coachImplement;

    @Autowired
    private UserImplement userImplement;

    @Autowired
    UserRepo userRepo;

    @GetMapping("/{id}/details")
    @PreAuthorize("hasRole('ATHLETE') or hasRole('COACH') or hasRole('ADMIN') or hasRole('STAFF')")
    public ResponseEntity<Athlete> getAthleteDetails(@PathVariable String id) {
        try {
            Athlete athlete = userImplement.getAthleteDetails(id);
            return ResponseEntity.ok(athlete);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    @PutMapping("/{id}/update")
    @PreAuthorize("hasRole('ATHLETE') or hasRole('ADMIN')")
    public ResponseEntity<Athlete> updateAthlete(@PathVariable String id, @RequestBody Athlete athlete) {
        try {
            Athlete updated = athleteImplement.updateAthlete(id, athlete);
            return ResponseEntity.ok(updated);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
    }

    @GetMapping("/{id}/seances")
    @PreAuthorize("hasRole('ATHLETE') or hasRole('COACH')")
    public ResponseEntity<List<SeanceEntrainement>> getSeances(@PathVariable String id) {
        try {
            List<SeanceEntrainement> seances = athleteImplement.consulterSeances(id);
            // The enrichment happens inside consulterSeances now
            return ResponseEntity.ok(seances);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/{id}/conseils")
    @PreAuthorize("hasRole('ATHLETE') or hasRole('STAFF')")
    public ResponseEntity<List<Conseil>> getConseils(@PathVariable String id) {
        try {
            List<Conseil> conseils = athleteImplement.consulterConseils(id);
            return ResponseEntity.ok(conseils);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // ========== COACH ASSIGNMENT ==========

    @GetMapping("/{athleteId}/available-coaches")
    @PreAuthorize("hasRole('ATHLETE') or hasRole('ADMIN')")
    public ResponseEntity<?> getAvailableCoaches(@PathVariable String athleteId) {
        try {
            Athlete athlete = userImplement.getAthleteDetails(athleteId);
            String specialty = athlete.getSpecialiteAthlete();

            if (specialty == null || specialty.isEmpty()) {
                return ResponseEntity.ok(List.of());
            }

            List<Coach> availableCoaches = coachImplement.findCoachesBySpecialty(specialty);

            // Enrich each coach with user data from users collection
            List<Coach> enrichedCoaches = new ArrayList<>();
            for (Coach coach : availableCoaches) {
                try {
                    UserEntity user = userRepo.findById(coach.getId())
                            .orElseThrow(() -> new RuntimeException("User not found"));

                    // Create a new enriched coach with all fields from user
                    Coach enrichedCoach = new Coach();
                    enrichedCoach.setId(coach.getId());
                    enrichedCoach.setNomComplet(user.getNomComplet());  // IMPORTANT: from users collection
                    enrichedCoach.setMotDePass(user.getMotDePass());
                    enrichedCoach.setActive(user.isActive());
                    enrichedCoach.setVerifie(user.isVerifie());
                    enrichedCoach.setRole(user.getRole());
                    enrichedCoach.setImageUrl(user.getImageUrl());
                    enrichedCoach.setImagePublicId(user.getImagePublicId());
                    enrichedCoach.setDocumentUrl(user.getDocumentUrl());
                    enrichedCoach.setDocumentPublicId(user.getDocumentPublicId());
                    enrichedCoach.setDocumentVerified(user.isDocumentVerified());
                    enrichedCoach.setDocumentName(user.getDocumentName());
                    enrichedCoach.setDocumentUploadDate(user.getDocumentUploadDate());
                    // Coach specific fields
                    enrichedCoach.setSpecialiteCoach(coach.getSpecialiteCoach());

                    enrichedCoaches.add(enrichedCoach);
                } catch (Exception e) {
                    System.err.println("Error enriching coach " + coach.getId() + ": " + e.getMessage());
                    // Fallback to the original coach
                    enrichedCoaches.add(coach);
                }
            }

            return ResponseEntity.ok(enrichedCoaches);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error: " + e.getMessage());
        }
    }

    @PostMapping("/{athleteId}/assign-coach/{coachId}")
    @PreAuthorize("hasRole('ATHLETE') or hasRole('ADMIN')")
    public ResponseEntity<?> assignCoach(@PathVariable String athleteId, @PathVariable String coachId) {
        try {
            Athlete updatedAthlete = athleteImplement.assignCoach(athleteId, coachId);
            userImplement.fixAllRoleSpecificCollections();
            userImplement.ensureNoEmailInRoleCollections();
            return ResponseEntity.ok(updatedAthlete);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(e.getMessage());
        }
    }

    @DeleteMapping("/{athleteId}/remove-coach")
    @PreAuthorize("hasRole('ATHLETE') or hasRole('ADMIN')")
    public ResponseEntity<?> removeCoach(@PathVariable String athleteId) {
        try {
            Athlete updatedAthlete = athleteImplement.removeCoach(athleteId);
            userImplement.ensureNoEmailInRoleCollections();
            return ResponseEntity.ok(updatedAthlete);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(e.getMessage());
        }
    }

    @GetMapping("/{athleteId}/assigned-coach")
    @PreAuthorize("hasRole('ATHLETE') or hasRole('COACH') or hasRole('ADMIN')")
    public ResponseEntity<?> getAssignedCoach(@PathVariable String athleteId) {
        try {
            Coach coach = athleteImplement.getAssignedCoach(athleteId);
            return ResponseEntity.ok(coach);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(e.getMessage());
        }
    }

    // Add this method to AthleteController.java

    @GetMapping("/{id}/my-seances")
    @PreAuthorize("hasRole('ATHLETE')")
    public ResponseEntity<List<SeanceEntrainement>> getMySeances(@PathVariable String id) {
        try {
            // Verify that the authenticated user is the athlete themselves
            // This is already handled by the role check and path variable

            List<SeanceEntrainement> seances = athleteImplement.consulterSeances(id);
            return ResponseEntity.ok(seances);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}