package com.example.SpringBoot.controllers;

import com.example.SpringBoot.entities.*;
import com.example.SpringBoot.payload.response.AthleteDTO;
import com.example.SpringBoot.repositories.StaffMedicalRepo;
import com.example.SpringBoot.repositories.UserRepo;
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
@RequestMapping("/coaches")
public class CoachController {

    @Autowired
    private CoachImplement coachImplement;

    @Autowired
    private UserImplement userImplement;

    @Autowired
    private StaffMedicalRepo staffRepo;

    @Autowired
    private UserRepo userRepo;

    @GetMapping("/{id}/details")
    @PreAuthorize("hasRole('COACH') or hasRole('ADMIN')")
    public ResponseEntity<Coach> getCoachDetails(@PathVariable String id) {
        try {
            Coach coach = userImplement.getCoachDetails(id);
            return ResponseEntity.ok(coach);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    // Dans CoachController.java - Ajouter des logs pour le debug

    @PutMapping("/{id}/update")
    @PreAuthorize("hasRole('COACH') or hasRole('ADMIN')")
    public ResponseEntity<Coach> updateCoach(@PathVariable String id, @RequestBody Coach coach) {
        try {
            System.out.println("=== Updating coach ===");
            System.out.println("Coach ID: " + id);
            System.out.println("New specialty: " + coach.getSpecialiteCoach());

            Coach updated = coachImplement.updateCoach(id, coach);

            System.out.println("Coach updated successfully");
            return ResponseEntity.ok(updated);
        } catch (Exception e) {
            System.err.println("Error updating coach: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
    }

    // Dans CoachController.java
    @GetMapping("/{coachId}/athletes")
    @PreAuthorize("hasRole('COACH') or hasRole('ADMIN') or hasRole('STAFF')")
    public ResponseEntity<List<AthleteDTO>> getAthletesByCoachId(@PathVariable String coachId) {
        try {
            System.out.println("=== CoachController.getAthletesByCoachId ===");
            System.out.println("Coach ID received: " + coachId);

            List<AthleteDTO> athletes = coachImplement.getAthletesByCoachId(coachId);

            System.out.println("Returning " + athletes.size() + " athletes");
            return ResponseEntity.ok(athletes);
        } catch (Exception e) {
            System.err.println("ERROR in CoachController: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // ======================= SEANCES MANAGEMENT =======================

    @GetMapping("/{coachId}/seances")
    @PreAuthorize("hasRole('COACH') or hasRole('ADMIN')")
    public ResponseEntity<List<SeanceEntrainement>> getAllSeances(@PathVariable String coachId) {
        try {
            List<SeanceEntrainement> seances = coachImplement.getAllSeances(coachId);
            return ResponseEntity.ok(seances);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/seances/{seanceId}")
    @PreAuthorize("hasRole('COACH') or hasRole('ADMIN')")
    public ResponseEntity<SeanceEntrainement> getSeanceById(@PathVariable String seanceId) {
        try {
            SeanceEntrainement seance = coachImplement.getSeanceById(seanceId);
            return ResponseEntity.ok(seance);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    @PostMapping("/{coachId}/seances")
    @PreAuthorize("hasRole('COACH') or hasRole('ADMIN')")
    public ResponseEntity<SeanceEntrainement> createSeance(
            @PathVariable String coachId,
            @RequestBody SeanceEntrainement seance) {
        try {
            SeanceEntrainement newSeance = coachImplement.ajouterSeance(seance, coachId);
            return new ResponseEntity<>(newSeance, HttpStatus.CREATED);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PutMapping("/{coachId}/seances/{seanceId}")
    @PreAuthorize("hasRole('COACH') or hasRole('ADMIN')")
    public ResponseEntity<SeanceEntrainement> updateSeance(
            @PathVariable String coachId,
            @PathVariable String seanceId,
            @RequestBody SeanceEntrainement seance) {
        try {
            SeanceEntrainement updatedSeance = coachImplement.updateSeance(seanceId, seance, coachId);
            return ResponseEntity.ok(updatedSeance);
        } catch (RuntimeException e) {
            if (e.getMessage().contains("permission")) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    @DeleteMapping("/{coachId}/seances/{seanceId}")
    @PreAuthorize("hasRole('COACH') or hasRole('ADMIN')")
    public ResponseEntity<HttpStatus> deleteSeance(
            @PathVariable String coachId,
            @PathVariable String seanceId) {
        try {
            coachImplement.deleteSeance(seanceId, coachId);
            return new ResponseEntity<>(HttpStatus.NO_CONTENT);
        } catch (RuntimeException e) {
            if (e.getMessage().contains("permission")) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    @PatchMapping("/seances/{seanceId}/toggle-complete")
    @PreAuthorize("hasRole('COACH') or hasRole('ADMIN')")
    public ResponseEntity<SeanceEntrainement> toggleSeanceComplete(@PathVariable String seanceId) {
        try {
            SeanceEntrainement seance = coachImplement.toggleSeanceComplete(seanceId);
            return ResponseEntity.ok(seance);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    @GetMapping("/athletes/{athleteId}/seances")
    @PreAuthorize("hasRole('COACH') or hasRole('ADMIN')")
    public ResponseEntity<List<SeanceEntrainement>> getSeancesByAthleteId(@PathVariable String athleteId) {
        try {
            List<SeanceEntrainement> seances = coachImplement.getSeancesByAthleteId(athleteId);
            return ResponseEntity.ok(seances);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // ======================= Rapports =======================

    @PostMapping("/rapports")
    @PreAuthorize("hasRole('COACH') or hasRole('ADMIN')")
    public ResponseEntity<Rapport> addRapport(@RequestBody Rapport rapport) {
        try {
            Rapport newRapport = coachImplement.ajouterRapport(rapport);
            return new ResponseEntity<>(newRapport, HttpStatus.CREATED);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/rapports/{id}")
    @PreAuthorize("hasRole('COACH') or hasRole('ADMIN')")
    public ResponseEntity<Rapport> getRapport(@PathVariable String id) {
        try {
            Rapport rapport = coachImplement.getRapportById(id);
            return ResponseEntity.ok(rapport);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    // ======================= STAFF ASSIGNMENT FOR COACHES =======================

    /**
     * Get available staff members for a coach based on coach's specialty
     */
    @GetMapping("/{coachId}/available-staff")
    @PreAuthorize("hasRole('COACH') or hasRole('ADMIN')")
    public ResponseEntity<?> getAvailableStaffForCoach(@PathVariable String coachId) {
        try {
            // Get coach details
            Coach coach = userImplement.getCoachDetails(coachId);
            String coachSpecialty = coach.getSpecialiteCoach();

            if (coachSpecialty == null || coachSpecialty.isEmpty()) {
                return ResponseEntity.ok(List.of());
            }

            // Get all staff members
            List<StaffMedical> allStaff = staffRepo.findAll();
            List<StaffMedical> availableStaff = new ArrayList<>();

            // Filter staff by specialty (case insensitive)
            for (StaffMedical staff : allStaff) {
                if (staff.getSpecialiteStaff() != null &&
                        staff.getSpecialiteStaff().equalsIgnoreCase(coachSpecialty)) {

                    // Enrich staff with user data
                    try {
                        UserEntity user = userRepo.findById(staff.getId())
                                .orElseThrow(() -> new RuntimeException("User not found"));

                        StaffMedical enrichedStaff = new StaffMedical();
                        enrichedStaff.setId(staff.getId());
                        enrichedStaff.setNomComplet(user.getNomComplet());
                        enrichedStaff.setEmail(user.getEmail());
                        enrichedStaff.setMotDePass(user.getMotDePass());
                        enrichedStaff.setActive(user.isActive());
                        enrichedStaff.setVerifie(user.isVerifie());
                        enrichedStaff.setRole(user.getRole());
                        enrichedStaff.setImageUrl(user.getImageUrl());
                        enrichedStaff.setImagePublicId(user.getImagePublicId());
                        enrichedStaff.setDocumentUrl(user.getDocumentUrl());
                        enrichedStaff.setDocumentPublicId(user.getDocumentPublicId());
                        enrichedStaff.setDocumentVerified(user.isDocumentVerified());
                        enrichedStaff.setDocumentName(user.getDocumentName());
                        enrichedStaff.setDocumentUploadDate(user.getDocumentUploadDate());
                        enrichedStaff.setSpecialiteStaff(staff.getSpecialiteStaff());

                        availableStaff.add(enrichedStaff);
                    } catch (Exception e) {
                        System.err.println("Error enriching staff " + staff.getId() + ": " + e.getMessage());
                        availableStaff.add(staff);
                    }
                }
            }

            return ResponseEntity.ok(availableStaff);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error: " + e.getMessage());
        }
    }

    /**
     * Assign staff to coach
     */
    /**
     * Assign staff to coach
     */
    @PostMapping("/{coachId}/assign-staff/{staffId}")
    @PreAuthorize("hasRole('COACH') or hasRole('ADMIN')")
    public ResponseEntity<?> assignStaffToCoach(@PathVariable String coachId, @PathVariable String staffId) {
        try {
            System.out.println("=== assignStaffToCoach ===");
            System.out.println("Coach ID: " + coachId);
            System.out.println("Staff ID: " + staffId);

            // Get coach
            Coach coach = userImplement.getCoachDetails(coachId);
            System.out.println("Coach found: " + coach.getNomComplet());
            System.out.println("Coach specialty: " + coach.getSpecialiteCoach());

            // Verify staff exists
            StaffMedical staff = staffRepo.findById(staffId)
                    .orElseThrow(() -> new RuntimeException("Staff not found"));
            System.out.println("Staff found: " + staff.getNomComplet());
            System.out.println("Staff specialty: " + staff.getSpecialiteStaff());

            // Verify specialty match
            if (!staff.getSpecialiteStaff().equalsIgnoreCase(coach.getSpecialiteCoach())) {
                throw new RuntimeException("Staff specialty (" + staff.getSpecialiteStaff() +
                        ") does not match coach specialty (" + coach.getSpecialiteCoach() + ")");
            }

            // Assign staff to coach
            coach.setStaffId(staffId);
            System.out.println("Setting staffId to: " + staffId);

            // Save the coach - this will call updateCoach
            Coach updatedCoach = coachImplement.updateCoach(coachId, coach);
            System.out.println("Updated coach staffId: " + updatedCoach.getStaffId());

            userImplement.ensureNoEmailInRoleCollections();

            // Return the updated coach
            return ResponseEntity.ok(updatedCoach);

        } catch (Exception e) {
            System.err.println("Error in assignStaffToCoach: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(e.getMessage());
        }
    }

    /**
     * Remove staff from coach
     */
    @DeleteMapping("/{coachId}/remove-staff")
    @PreAuthorize("hasRole('COACH') or hasRole('ADMIN')")
    public ResponseEntity<?> removeStaffFromCoach(@PathVariable String coachId) {
        try {
            Coach coach = userImplement.getCoachDetails(coachId);
            coach.setStaffId(null);
            Coach updatedCoach = coachImplement.updateCoach(coachId, coach);
            userImplement.ensureNoEmailInRoleCollections();
            return ResponseEntity.ok(updatedCoach);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(e.getMessage());
        }
    }

    /**
     * Get assigned staff for coach
     */
    @GetMapping("/{coachId}/assigned-staff")
    @PreAuthorize("hasRole('COACH') or hasRole('ADMIN')")
    public ResponseEntity<?> getAssignedStaffForCoach(@PathVariable String coachId) {
        try {
            Coach coach = userImplement.getCoachDetails(coachId);

            if (coach.getStaffId() == null) {
                return ResponseEntity.ok(null);
            }

            StaffMedical staff = staffRepo.findById(coach.getStaffId())
                    .orElseThrow(() -> new RuntimeException("Staff not found"));

            // Enrich staff with user data
            try {
                UserEntity user = userRepo.findById(staff.getId())
                        .orElseThrow(() -> new RuntimeException("User not found"));

                StaffMedical enrichedStaff = new StaffMedical();
                enrichedStaff.setId(staff.getId());
                enrichedStaff.setNomComplet(user.getNomComplet());
                enrichedStaff.setEmail(user.getEmail());
                enrichedStaff.setMotDePass(user.getMotDePass());
                enrichedStaff.setActive(user.isActive());
                enrichedStaff.setVerifie(user.isVerifie());
                enrichedStaff.setRole(user.getRole());
                enrichedStaff.setImageUrl(user.getImageUrl());
                enrichedStaff.setImagePublicId(user.getImagePublicId());
                enrichedStaff.setDocumentUrl(user.getDocumentUrl());
                enrichedStaff.setDocumentPublicId(user.getDocumentPublicId());
                enrichedStaff.setDocumentVerified(user.isDocumentVerified());
                enrichedStaff.setDocumentName(user.getDocumentName());
                enrichedStaff.setDocumentUploadDate(user.getDocumentUploadDate());
                enrichedStaff.setSpecialiteStaff(staff.getSpecialiteStaff());

                return ResponseEntity.ok(enrichedStaff);
            } catch (Exception e) {
                return ResponseEntity.ok(staff);
            }
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(e.getMessage());
        }
    }
}