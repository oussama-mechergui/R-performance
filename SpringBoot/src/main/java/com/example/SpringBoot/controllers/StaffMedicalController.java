package com.example.SpringBoot.controllers;

import com.example.SpringBoot.entities.*;
import com.example.SpringBoot.serviceImplement.StaffMedicalImplement;
import com.example.SpringBoot.serviceImplement.UserImplement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/staff")
public class StaffMedicalController {

    @Autowired
    private StaffMedicalImplement staffImplement;

    @Autowired
    private UserImplement userImplement;

    @GetMapping("/{id}/details")
    @PreAuthorize("hasRole('STAFF') or hasRole('ADMIN')")
    public ResponseEntity<StaffMedical> getStaffDetails(@PathVariable String id) {
        try {
            StaffMedical staff = userImplement.getStaffDetails(id);
            return ResponseEntity.ok(staff);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    // Dans StaffMedicalController.java - Ajouter des logs pour le debug

    @PutMapping("/{id}/update")
    @PreAuthorize("hasRole('STAFF') or hasRole('ADMIN')")
    public ResponseEntity<StaffMedical> updateStaff(@PathVariable String id, @RequestBody StaffMedical staff) {
        try {
            System.out.println("=== Updating staff ===");
            System.out.println("Staff ID: " + id);
            System.out.println("New specialty: " + staff.getSpecialiteStaff());

            StaffMedical updated = staffImplement.updateStaff(id, staff);

            System.out.println("Staff updated successfully");
            return ResponseEntity.ok(updated);
        } catch (Exception e) {
            System.err.println("Error updating staff: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
    }

    // ======================= Conseils =======================

    @PostMapping("/{staffId}/conseils/{athleteId}")
    @PreAuthorize("hasRole('STAFF') or hasRole('ADMIN')")
    public ResponseEntity<Conseil> addConseil(
            @PathVariable String staffId,
            @PathVariable String athleteId,
            @RequestBody Conseil conseil) {
        try {
            Conseil newConseil = staffImplement.addConseil(conseil, staffId, athleteId);
            return new ResponseEntity<>(newConseil, HttpStatus.CREATED);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/athletes/{athleteId}/conseils")
    @PreAuthorize("hasRole('STAFF') or hasRole('ATHLETE') or hasRole('ADMIN')")
    public ResponseEntity<List<Conseil>> getConseilsByAthlete(@PathVariable String athleteId) {
        try {
            List<Conseil> conseils = staffImplement.getConseilsByAthleteId(athleteId);
            return ResponseEntity.ok(conseils);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/{staffId}/conseils")
    @PreAuthorize("hasRole('STAFF') or hasRole('ADMIN')")
    public ResponseEntity<List<Conseil>> getConseilsByStaff(@PathVariable String staffId) {
        try {
            List<Conseil> conseils = staffImplement.getConseilsByStaffId(staffId);
            return ResponseEntity.ok(conseils);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // ======================= COACH ASSIGNMENT FOR STAFF =======================

    /**
     * Get available coaches for an athlete (staff medical access)
     */
    @GetMapping("/athletes/{athleteId}/available-coaches")
    @PreAuthorize("hasRole('STAFF') or hasRole('ADMIN')")
    public ResponseEntity<?> getAvailableCoachesForStaff(@PathVariable String athleteId) {
        try {
            List<Coach> availableCoaches = staffImplement.getAvailableCoachesForAthlete(athleteId);
            return ResponseEntity.ok(availableCoaches);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error: " + e.getMessage());
        }
    }

    /**
     * Assign coach to athlete (staff medical access)
     */
    @PostMapping("/athletes/{athleteId}/assign-coach/{coachId}")
    @PreAuthorize("hasRole('STAFF') or hasRole('ADMIN')")
    public ResponseEntity<?> assignCoachForStaff(@PathVariable String athleteId, @PathVariable String coachId) {
        try {
            Athlete updatedAthlete = staffImplement.assignCoachToAthlete(athleteId, coachId);
            userImplement.fixAllRoleSpecificCollections();
            userImplement.ensureNoEmailInRoleCollections();
            return ResponseEntity.ok(updatedAthlete);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(e.getMessage());
        }
    }

    /**
     * Remove coach from athlete (staff medical access)
     */
    @DeleteMapping("/athletes/{athleteId}/remove-coach")
    @PreAuthorize("hasRole('STAFF') or hasRole('ADMIN')")
    public ResponseEntity<?> removeCoachForStaff(@PathVariable String athleteId) {
        try {
            Athlete updatedAthlete = staffImplement.removeCoachFromAthlete(athleteId);
            userImplement.ensureNoEmailInRoleCollections();
            return ResponseEntity.ok(updatedAthlete);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(e.getMessage());
        }
    }

    /**
     * Get assigned coach for an athlete (staff medical access)
     */
    @GetMapping("/athletes/{athleteId}/assigned-coach")
    @PreAuthorize("hasRole('STAFF') or hasRole('ADMIN')")
    public ResponseEntity<?> getAssignedCoachForStaff(@PathVariable String athleteId) {
        try {
            Coach coach = staffImplement.getAssignedCoachForAthlete(athleteId);
            return ResponseEntity.ok(coach);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(e.getMessage());
        }
    }
}