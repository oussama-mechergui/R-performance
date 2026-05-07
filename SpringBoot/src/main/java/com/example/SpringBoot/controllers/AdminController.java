package com.example.SpringBoot.controllers;

import com.example.SpringBoot.entities.*;
import com.example.SpringBoot.payload.request.AssignRoleRequest;
import com.example.SpringBoot.payload.response.MessageResponse;
import com.example.SpringBoot.repositories.*;
import com.example.SpringBoot.serviceImplement.UserImplement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    @Autowired
    private UserRepo userRepo;

    @Autowired
    private AthleteRepo athleteRepo;

    @Autowired
    private CoachRepo coachRepo;

    @Autowired
    private StaffMedicalRepo staffRepo;

    @Autowired
    private AdminRepo adminRepo;

    @Autowired
    private UserImplement userService;

    @Autowired
    private MongoTemplate mongoTemplate;

    // Dans AdminController.java - Modifier la méthode assignRole

    @PostMapping("/assign-role/{userId}")
    public ResponseEntity<?> assignRole(@PathVariable String userId, @RequestBody AssignRoleRequest request) {
        UserEntity user = userRepo.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (user.getDocumentUrl() == null || user.getDocumentUrl().isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(new MessageResponse("L'utilisateur doit d'abord uploader un document"));
        }

        user.setRole(request.getRole());
        userRepo.save(user);

        // First, delete any existing role-specific document
        switch (request.getRole()) {
            case "ATHLETE":
                athleteRepo.findById(user.getId()).ifPresent(a -> athleteRepo.deleteById(user.getId()));
                break;
            case "COACH":
                coachRepo.findById(user.getId()).ifPresent(c -> coachRepo.deleteById(user.getId()));
                break;
            case "STAFF":
                staffRepo.findById(user.getId()).ifPresent(s -> staffRepo.deleteById(user.getId()));
                break;
            case "ADMIN":
                adminRepo.findById(user.getId()).ifPresent(a -> adminRepo.deleteById(user.getId()));
                break;
        }

        // Create new role-specific entity WITHOUT email and other common fields
        switch (request.getRole()) {
            case "ATHLETE":
                Athlete athlete = new Athlete();
                // ONLY set the ID - all other common fields should NOT be in this collection
                athlete.setId(user.getId());
                athlete.setSpecialiteAthlete(request.getSpecialiteAthlete());
                int code;
                do {
                    code = (int)(Math.random() * 1000000);
                } while(athleteRepo.existsByCodeAthlete(code));
                athlete.setCodeAthlete(code);
                // DO NOT set any common fields here
                athleteRepo.save(athlete);
                break;

            case "COACH":
                Coach coach = new Coach();
                // ONLY set the ID
                coach.setId(user.getId());
                coach.setSpecialiteCoach(request.getSpecialiteCoach());
                // DO NOT set any common fields here
                coachRepo.save(coach);
                break;

            case "STAFF":
                StaffMedical staff = new StaffMedical();
                // ONLY set the ID
                staff.setId(user.getId());
                staff.setSpecialiteStaff(request.getSpecialiteStaff());
                // DO NOT set any common fields here
                staffRepo.save(staff);
                break;

            case "ADMIN":
                Admin admin = new Admin();
                // ONLY set the ID
                admin.setId(user.getId());
                // DO NOT set any common fields here
                adminRepo.save(admin);
                break;

            default:
                return ResponseEntity.badRequest().body(new MessageResponse("Rôle invalide"));
        }

        // Force cleanup of role collections to remove any stray fields
        userService.ensureNoEmailInRoleCollections();

        return ResponseEntity.ok(Map.of(
                "message", "Rôle assigné avec succès",
                "user", user,
                "documentVerified", user.isDocumentVerified()
        ));
    }

    // Helper method that does NOT copy email
    private void copyUserToRoleWithoutEmail(UserEntity source, UserEntity target) {
        target.setId(source.getId());
        target.setNomComplet(source.getNomComplet());
        // IMPORTANT: Do NOT copy email
        target.setMotDePass(source.getMotDePass());
        target.setActive(source.isActive());
        target.setVerifie(source.isVerifie());
        target.setRole(source.getRole());
        target.setImageUrl(source.getImageUrl());
        target.setImagePublicId(source.getImagePublicId());
        target.setDocumentUrl(source.getDocumentUrl());
        target.setDocumentPublicId(source.getDocumentPublicId());
        target.setDocumentVerified(source.isDocumentVerified());
        target.setDocumentName(source.getDocumentName());
        target.setDocumentUploadDate(source.getDocumentUploadDate());
        // Ensure email is null
        target.setEmail(null);
    }

    @PutMapping("/activate/{userId}")
    public ResponseEntity<?> activateUser(@PathVariable String userId) {
        UserEntity user = userRepo.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        user.setActive(true);
        user.setVerifie(false);
        userRepo.save(user);
        return ResponseEntity.ok(Map.of("message", "Utilisateur activé"));
    }

    @PutMapping("/deactivate/{userId}")
    public ResponseEntity<?> deactivateUser(@PathVariable String userId) {
        UserEntity user = userRepo.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        user.setActive(false);
        userRepo.save(user);
        return ResponseEntity.ok(Map.of("message", "Utilisateur désactivé"));
    }

    @GetMapping("/pending-users")
    public ResponseEntity<List<UserEntity>> getPendingUsers() {
        List<UserEntity> pendingUsers = userRepo.findByRole("PENDING");
        return ResponseEntity.ok(pendingUsers);
    }

    @GetMapping("/users")
    public ResponseEntity<List<UserEntity>> getAllUsers() {
        return ResponseEntity.ok(userRepo.findAll());
    }

    @GetMapping("/users/{id}")
    public ResponseEntity<UserEntity> getUserById(@PathVariable String id) {
        UserEntity user = userRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return ResponseEntity.ok(user);
    }

    @PostMapping("/force-cleanup-all")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> forceCleanupAll() {
        try {
            List<String> collections = Arrays.asList("athletes", "coachs", "staff_medical", "admins");

            for (String collection : collections) {
                // Remove email field from all documents
                Query query = new Query();
                Update update = new Update().unset("email");
                mongoTemplate.updateMulti(query, update, collection);

                // Try to drop email index
                try {
                    mongoTemplate.getCollection(collection).dropIndex("email_1");
                } catch (Exception e) {
                    // Index doesn't exist
                }
            }

            return ResponseEntity.ok(Map.of(
                    "message", "Complete cleanup executed successfully!",
                    "status", "success"
            ));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of(
                    "error", "Cleanup failed: " + e.getMessage(),
                    "status", "error"
            ));
        }
    }

    /**
     * Get available staff for coach (admin access)
     */
    @GetMapping("/coaches/{coachId}/available-staff")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> getAvailableStaffForCoachAdmin(@PathVariable String coachId) {
        try {
            // Get coach details
            Coach coach = userService.getCoachDetails(coachId);
            String coachSpecialty = coach.getSpecialiteCoach();

            if (coachSpecialty == null || coachSpecialty.isEmpty()) {
                return ResponseEntity.ok(List.of());
            }

            // Get all staff members
            List<StaffMedical> allStaff = staffRepo.findAll();
            List<StaffMedical> availableStaff = new ArrayList<>();

            // Filter staff by specialty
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

    @GetMapping("/debug-coach-assignments/{coachId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> debugCoachAssignments(@PathVariable String coachId) {
        Coach coach = coachRepo.findById(coachId).orElse(null);
        List<Athlete> athletes = athleteRepo.findByCoachId(coachId);

        Map<String, Object> result = new HashMap<>();
        result.put("coach", coach);
        result.put("coachSpecialty", coach != null ? coach.getSpecialiteCoach() : null);
        result.put("athletesCount", athletes.size());
        result.put("athletes", athletes.stream()
                .map(a -> Map.of(
                        "id", a.getId(),
                        "name", a.getNomComplet(),
                        "specialty", a.getSpecialiteAthlete()
                ))
                .collect(Collectors.toList()));

        return ResponseEntity.ok(result);
    }

    @GetMapping("/debug-staff-assignments/{staffId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> debugStaffAssignments(@PathVariable String staffId) {
        StaffMedical staff = staffRepo.findById(staffId).orElse(null);
        List<Coach> coaches = coachRepo.findAll().stream()
                .filter(c -> staffId.equals(c.getStaffId()))
                .collect(Collectors.toList());

        Map<String, Object> result = new HashMap<>();
        result.put("staff", staff);
        result.put("staffSpecialty", staff != null ? staff.getSpecialiteStaff() : null);
        result.put("coachesCount", coaches.size());
        result.put("coaches", coaches.stream()
                .map(c -> Map.of(
                        "id", c.getId(),
                        "name", c.getNomComplet(),
                        "specialty", c.getSpecialiteCoach()
                ))
                .collect(Collectors.toList()));

        return ResponseEntity.ok(result);
    }

    @PostMapping("/cleanup-all-assignments")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> cleanupAllAssignments() {
        try {
            // Supprimer toutes les assignations de coaches aux athlètes
            List<Athlete> allAthletes = athleteRepo.findAll();
            int athleteCount = 0;
            for (Athlete athlete : allAthletes) {
                if (athlete.getCoachId() != null) {
                    athlete.setCoachId(null);
                    athleteRepo.save(athlete);
                    athleteCount++;
                }
            }

            // Supprimer toutes les assignations de staff aux coaches
            List<Coach> allCoaches = coachRepo.findAll();
            int coachCount = 0;
            for (Coach coach : allCoaches) {
                if (coach.getStaffId() != null) {
                    coach.setStaffId(null);
                    coachRepo.save(coach);
                    coachCount++;
                }
            }

            Map<String, Object> result = new HashMap<>();
            result.put("message", "All assignments cleaned up");
            result.put("athletesUpdated", athleteCount);
            result.put("coachesUpdated", coachCount);

            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error: " + e.getMessage());
        }
    }
}