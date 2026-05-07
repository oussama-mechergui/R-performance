package com.example.SpringBoot.controllers;

import com.example.SpringBoot.entities.*;
import com.example.SpringBoot.payload.request.UpdateUserRequest;
import com.example.SpringBoot.payload.request.UserCreationRequest;
import com.example.SpringBoot.payload.response.MessageResponse;
import com.example.SpringBoot.payload.response.UserWithRoleDetailsDTO;
import com.example.SpringBoot.repositories.UserRepo;
import com.example.SpringBoot.security.JwtUtils;
import com.example.SpringBoot.security.UserDetailsImpl;
import com.example.SpringBoot.serviceImplement.UserImplement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/users")
public class UserController {

    @Autowired
    private UserImplement userImplement;

    @Autowired
    private UserRepo userRepo;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtils jwtUtils;

    // ==================== INSCRIPTION ====================

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody UserCreationRequest request) {
        try {
            // Vérifier si l'email existe déjà
            if (userRepo.existsByEmail(request.getEmail())) {
                return ResponseEntity.badRequest()
                        .body(new MessageResponse("Email already exists"));
            }

            // Créer l'utilisateur SANS rôle (sera "PENDING" par défaut)
            UserEntity user = new UserEntity();
            user.setNomComplet(request.getNomComplet());
            user.setEmail(request.getEmail());
            user.setMotDePass(passwordEncoder.encode(request.getMotDePass()));
            user.setActive(false);
            user.setVerifie(false);
            user.setRole("PENDING");

            UserEntity savedUser = userRepo.save(user);


            Map<String, Object> response = new HashMap<>();
            response.put("message", "Inscription réussie. En attente d'activation par l'admin.");
            response.put("userId", savedUser.getId());
            response.put("email", savedUser.getEmail());

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(new MessageResponse("Error: " + e.getMessage()));
        }
    }

    // ==================== VÉRIFICATION EMAIL ====================

    @PostMapping("/send-verification")
    public ResponseEntity<?> sendVerificationCode(@RequestParam String email) {
        try {
            userImplement.sendVerificationCode(email);
            return ResponseEntity.ok(new MessageResponse("Verification code sent successfully"));
        } catch (RuntimeException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, ex.getMessage());
        }
    }

    @PostMapping("/verify")
    public ResponseEntity<?> verifyCode(@RequestParam String email, @RequestParam String code) {
        try {
            UserEntity user = userImplement.verifyCode(email, code);
            return ResponseEntity.ok(user);
        } catch (RuntimeException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        }
    }

    // ==================== MOT DE PASSE OUBLIÉ ====================

    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(@RequestParam String email) {
        try {
            String token = userImplement.generateResetToken(email);
            String resetLink = "http://localhost:4200/reset-password?token=" + token;
            userImplement.sendPasswordResetEmail(email, resetLink);
            return ResponseEntity.ok(new MessageResponse("Email envoyé avec succès"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new MessageResponse("Utilisateur introuvable"));
        }
    }

    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(@RequestParam String token,
                                           @RequestParam String newPassword) {
        try {
            if (!jwtUtils.validateJwtToken(token)) {
                return ResponseEntity.badRequest()
                        .body(new MessageResponse("Token invalide ou expiré"));
            }

            String email = jwtUtils.getUserNameFromJwtToken(token);
            userImplement.resetPassword(email, newPassword);

            return ResponseEntity.ok(new MessageResponse("Mot de passe réinitialisé avec succès"));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(new MessageResponse("Erreur : " + e.getMessage()));
        }
    }

    // ==================== CRUD UTILISATEURS ====================

    /**
     * Récupérer tous les utilisateurs (admin seulement)
     */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UserEntity>> getAllUsers() {
        return ResponseEntity.ok(userImplement.getAllUsers());
    }

    /**
     * Récupérer un utilisateur par ID (admin ou l'utilisateur lui-même)
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or #id == authentication.principal.id")
    public ResponseEntity<UserEntity> getUserById(@PathVariable String id) {
        return ResponseEntity.ok(userImplement.getUserById(id));
    }

    /**
     * Mettre à jour un utilisateur (admin ou l'utilisateur lui-même)
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or #id == authentication.principal.id")
    public ResponseEntity<UserEntity> updateUser(@PathVariable String id, @RequestBody UserEntity user) {
        return ResponseEntity.ok(userImplement.updateUser(id, user));
    }

    /**
     * Supprimer un utilisateur (admin seulement)
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> deleteUser(@PathVariable String id) {
        userImplement.deleteUser(id);
        return ResponseEntity.ok(new MessageResponse("Utilisateur supprimé avec succès"));
    }

    // ==================== GESTION DES RÔLES ====================

    /**
     * Récupérer les utilisateurs par rôle (admin seulement)
     */
    // In UserController.java

    /**
     * Récupérer les utilisateurs par rôle (admin seulement)
     */
    // In UserController.java - Replace the getUsersByRole method

    @GetMapping("/role/{role}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> getUsersByRole(@PathVariable String role) {
        List<UserEntity> users = userImplement.getUsersByRole(role);

        // For each role, we need to enrich with role-specific data
        List<?> enrichedUsers;

        switch (role.toUpperCase()) {
            case "ATHLETE":
                List<Map<String, Object>> athletes = new ArrayList<>();
                for (UserEntity user : users) {
                    Map<String, Object> athleteData = new HashMap<>();
                    // Copy common fields from user
                    athleteData.put("id", user.getId());
                    athleteData.put("nomComplet", user.getNomComplet());
                    athleteData.put("email", user.getEmail());
                    athleteData.put("motDePass", user.getMotDePass());
                    athleteData.put("active", user.isActive());
                    athleteData.put("verifie", user.isVerifie());
                    athleteData.put("imageUrl", user.getImageUrl());
                    athleteData.put("imagePublicId", user.getImagePublicId());
                    athleteData.put("documentUrl", user.getDocumentUrl());
                    athleteData.put("documentPublicId", user.getDocumentPublicId());
                    athleteData.put("documentVerified", user.isDocumentVerified());
                    athleteData.put("documentName", user.getDocumentName());
                    athleteData.put("documentUploadDate", user.getDocumentUploadDate());
                    athleteData.put("role", user.getRole());

                    // Get athlete-specific fields
                    try {
                        Athlete athlete = userImplement.getAthleteDetails(user.getId());
                        athleteData.put("specialiteAthlete", athlete.getSpecialiteAthlete());
                        athleteData.put("codeAthlete", athlete.getCodeAthlete());
                        athleteData.put("coachId", athlete.getCoachId());
                    } catch (Exception e) {
                        // Athlete doesn't exist in role collection yet
                        athleteData.put("specialiteAthlete", "");
                        athleteData.put("codeAthlete", null);
                        athleteData.put("coachId", null);
                    }
                    athletes.add(athleteData);
                }
                return ResponseEntity.ok(athletes);

            case "COACH":
                List<Map<String, Object>> coaches = new ArrayList<>();
                for (UserEntity user : users) {
                    Map<String, Object> coachData = new HashMap<>();
                    // Copy common fields
                    coachData.put("id", user.getId());
                    coachData.put("nomComplet", user.getNomComplet());
                    coachData.put("email", user.getEmail());
                    coachData.put("motDePass", user.getMotDePass());
                    coachData.put("active", user.isActive());
                    coachData.put("verifie", user.isVerifie());
                    coachData.put("imageUrl", user.getImageUrl());
                    coachData.put("imagePublicId", user.getImagePublicId());
                    coachData.put("documentUrl", user.getDocumentUrl());
                    coachData.put("documentPublicId", user.getDocumentPublicId());
                    coachData.put("documentVerified", user.isDocumentVerified());
                    coachData.put("documentName", user.getDocumentName());
                    coachData.put("documentUploadDate", user.getDocumentUploadDate());
                    coachData.put("role", user.getRole());

                    // Get coach-specific fields
                    try {
                        Coach coach = userImplement.getCoachDetails(user.getId());
                        coachData.put("specialiteCoach", coach.getSpecialiteCoach());
                    } catch (Exception e) {
                        coachData.put("specialiteCoach", "");
                    }
                    coaches.add(coachData);
                }
                return ResponseEntity.ok(coaches);

            case "STAFF":
                List<Map<String, Object>> staffList = new ArrayList<>();
                for (UserEntity user : users) {
                    Map<String, Object> staffData = new HashMap<>();
                    // Copy common fields
                    staffData.put("id", user.getId());
                    staffData.put("nomComplet", user.getNomComplet());
                    staffData.put("email", user.getEmail());
                    staffData.put("motDePass", user.getMotDePass());
                    staffData.put("active", user.isActive());
                    staffData.put("verifie", user.isVerifie());
                    staffData.put("imageUrl", user.getImageUrl());
                    staffData.put("imagePublicId", user.getImagePublicId());
                    staffData.put("documentUrl", user.getDocumentUrl());
                    staffData.put("documentPublicId", user.getDocumentPublicId());
                    staffData.put("documentVerified", user.isDocumentVerified());
                    staffData.put("documentName", user.getDocumentName());
                    staffData.put("documentUploadDate", user.getDocumentUploadDate());
                    staffData.put("role", user.getRole());

                    // Get staff-specific fields
                    try {
                        StaffMedical staff = userImplement.getStaffDetails(user.getId());
                        staffData.put("specialiteStaff", staff.getSpecialiteStaff());
                    } catch (Exception e) {
                        staffData.put("specialiteStaff", "");
                    }
                    staffList.add(staffData);
                }
                return ResponseEntity.ok(staffList);

            case "ADMIN":
                List<Map<String, Object>> admins = new ArrayList<>();
                for (UserEntity user : users) {
                    Map<String, Object> adminData = new HashMap<>();
                    adminData.put("id", user.getId());
                    adminData.put("nomComplet", user.getNomComplet());
                    adminData.put("email", user.getEmail());
                    adminData.put("motDePass", user.getMotDePass());
                    adminData.put("active", user.isActive());
                    adminData.put("verifie", user.isVerifie());
                    adminData.put("imageUrl", user.getImageUrl());
                    adminData.put("imagePublicId", user.getImagePublicId());
                    adminData.put("documentUrl", user.getDocumentUrl());
                    adminData.put("documentPublicId", user.getDocumentPublicId());
                    adminData.put("documentVerified", user.isDocumentVerified());
                    adminData.put("documentName", user.getDocumentName());
                    adminData.put("documentUploadDate", user.getDocumentUploadDate());
                    adminData.put("role", user.getRole());
                    admins.add(adminData);
                }
                return ResponseEntity.ok(admins);

            default:
                return ResponseEntity.ok(users);
        }
    }

    /**
     * Changer le rôle d'un utilisateur (admin seulement)
     */
    @PutMapping("/{id}/role")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserEntity> changeUserRole(@PathVariable String id, @RequestParam String newRole) {
        return ResponseEntity.ok(userImplement.changeUserRole(id, newRole));
    }

    // ==================== ACTIVATION/DÉSACTIVATION ====================

    /**
     * Activer un utilisateur (admin seulement)
     */
    @PutMapping("/{id}/activate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserEntity> activateUser(@PathVariable String id) {
        return ResponseEntity.ok(userImplement.activateUser(id));
    }

    /**
     * Désactiver un utilisateur (admin seulement)
     */
    @PutMapping("/{id}/deactivate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserEntity> deactivateUser(@PathVariable String id) {
        return ResponseEntity.ok(userImplement.deactivateUser(id));
    }

    // ==================== DONNÉES SPÉCIFIQUES PAR RÔLE ====================

    /**
     * Récupérer les détails d'un athlète (admin ou l'athlète lui-même)
     */
    @GetMapping("/{id}/athlete-details")
    @PreAuthorize("hasRole('ADMIN') or #id == authentication.principal.id")
    public ResponseEntity<Athlete> getAthleteDetails(@PathVariable String id) {
        return ResponseEntity.ok(userImplement.getAthleteDetails(id));
    }

    /**
     * Récupérer les détails d'un coach (admin ou le coach lui-même)
     */
    @GetMapping("/{id}/coach-details")
    @PreAuthorize("hasRole('ADMIN') or #id == authentication.principal.id")
    public ResponseEntity<Coach> getCoachDetails(@PathVariable String id) {
        return ResponseEntity.ok(userImplement.getCoachDetails(id));
    }

    /**
     * Récupérer les détails d'un staff médical (admin ou le staff lui-même)
     */
    @GetMapping("/{id}/staff-details")
    @PreAuthorize("hasRole('ADMIN') or #id == authentication.principal.id")
    public ResponseEntity<StaffMedical> getStaffDetails(@PathVariable String id) {
        return ResponseEntity.ok(userImplement.getStaffDetails(id));
    }

    // ==================== GESTION DES IMAGES ====================

    /**
     * Mettre à jour l'image de profil
     */
    @PutMapping("/{id}/profile-image")
    @PreAuthorize("hasRole('ADMIN') or #id == authentication.principal.id")
    public ResponseEntity<UserEntity> updateProfileImage(
            @PathVariable String id,
            @RequestParam String imageUrl,
            @RequestParam String imagePublicId) {
        return ResponseEntity.ok(userImplement.updateUserProfileImage(id, imageUrl, imagePublicId));
    }

    // ==================== GESTION DES DOCUMENTS ====================

    /**
     * Mettre à jour le document
     */
    @PutMapping("/{id}/document")
    @PreAuthorize("hasRole('ADMIN') or #id == authentication.principal.id")
    public ResponseEntity<UserEntity> updateDocument(
            @PathVariable String id,
            @RequestParam String documentUrl,
            @RequestParam String documentPublicId,
            @RequestParam String documentName) {
        return ResponseEntity.ok(userImplement.updateUserDocument(id, documentUrl, documentPublicId, documentName));
    }

    /**
     * Récupérer les informations du document (admin seulement)
     */
    @GetMapping("/{id}/document")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> getUserDocument(@PathVariable String id) {
        return ResponseEntity.ok(userImplement.getUserDocument(id));
    }

    // ==================== DEBUG ====================

    @GetMapping("/debug/{email}")
    public ResponseEntity<?> debugUser(@PathVariable String email) {
        try {
            UserEntity user = userImplement.getUserByEmail(email);
            Map<String, Object> debug = new HashMap<>();
            debug.put("email", user.getEmail());
            debug.put("active", user.isActive());
            debug.put("verifie", user.isVerifie());
            debug.put("role", user.getRole());
            debug.put("id", user.getId());
            debug.put("class", user.getClass().getSimpleName());

            return ResponseEntity.ok(debug);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "User not found: " + e.getMessage()));
        }
    }

    // In UserController.java - Add this endpoint

    @PutMapping("/{id}/update-with-role")
    @PreAuthorize("hasRole('ADMIN') or #id == authentication.principal.id")
    public ResponseEntity<?> updateUserWithRoleDetails(
            @PathVariable String id,
            @RequestBody UpdateUserRequest request) {
        try {
            UserEntity updatedUser = userImplement.updateUserWithRoleDetails(id, request);

            // Also fix role-specific collections to ensure no email duplication
            userImplement.fixAllRoleSpecificCollections();

            Map<String, Object> response = new HashMap<>();
            response.put("message", "Utilisateur mis à jour avec succès");
            response.put("user", updatedUser);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new MessageResponse("Erreur: " + e.getMessage()));
        }
    }

    // In UserController.java - Add this endpoint

    /**
     * Get all users with their role-specific details merged as DTOs
     * This returns users with all their specific fields (specialiteAthlete, codeAthlete, etc.)
     */
    @GetMapping("/all-with-details")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UserWithRoleDetailsDTO>> getAllUsersWithRoleDetails() {
        List<UserWithRoleDetailsDTO> enrichedUsers = userImplement.getAllUsersWithRoleDetailsAsDTO();
        return ResponseEntity.ok(enrichedUsers);
    }

    // Dans UserController.java - Ajoutez cette méthode

    /**
     * Récupérer le profil complet de l'utilisateur connecté avec tous ses détails spécifiques
     * Ce endpoint fonctionne pour tous les rôles (ATHLETE, COACH, STAFF, ADMIN)
     */
    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> getMyProfile() {
        try {
            // Récupérer l'utilisateur authentifié
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();
            String userId = userDetails.getId();

            // Récupérer l'utilisateur de base
            UserEntity user = userImplement.getUserById(userId);

            // Enrichir avec les données spécifiques selon le rôle
            Map<String, Object> profile = new HashMap<>();
            profile.put("id", user.getId());
            profile.put("nomComplet", user.getNomComplet());
            profile.put("email", user.getEmail());
            profile.put("active", user.isActive());
            profile.put("verifie", user.isVerifie());
            profile.put("role", user.getRole());
            profile.put("imageUrl", user.getImageUrl());
            profile.put("imagePublicId", user.getImagePublicId());
            profile.put("documentUrl", user.getDocumentUrl());
            profile.put("documentName", user.getDocumentName());
            profile.put("documentVerified", user.isDocumentVerified());
            profile.put("documentUploadDate", user.getDocumentUploadDate());

            // Ajouter les champs spécifiques selon le rôle
            switch (user.getRole()) {
                case "ATHLETE":
                    try {
                        Athlete athlete = userImplement.getAthleteDetails(userId);
                        profile.put("specialiteAthlete", athlete.getSpecialiteAthlete());
                        profile.put("codeAthlete", athlete.getCodeAthlete());
                        profile.put("coachId", athlete.getCoachId());
                    } catch (Exception e) {
                        // Athlete n'existe pas encore, mettre des valeurs par défaut
                        profile.put("specialiteAthlete", "");
                        profile.put("codeAthlete", null);
                        profile.put("coachId", null);
                    }
                    break;

                case "COACH":
                    try {
                        Coach coach = userImplement.getCoachDetails(userId);
                        profile.put("specialiteCoach", coach.getSpecialiteCoach());
                    } catch (Exception e) {
                        profile.put("specialiteCoach", "");
                    }
                    break;

                case "STAFF":
                    try {
                        StaffMedical staff = userImplement.getStaffDetails(userId);
                        profile.put("specialiteStaff", staff.getSpecialiteStaff());
                    } catch (Exception e) {
                        profile.put("specialiteStaff", "");
                    }
                    break;

                case "ADMIN":
                    // Pas de champs spécifiques pour admin
                    break;
            }

            return ResponseEntity.ok(profile);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new MessageResponse("Error: " + e.getMessage()));
        }
    }

    /**
     * Mettre à jour le profil de l'utilisateur connecté avec tous ses détails
     */
    @PutMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> updateMyProfile(@RequestBody UpdateUserRequest request) {
        try {
            // Récupérer l'utilisateur authentifié
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();
            String userId = userDetails.getId();

            // Mettre à jour l'utilisateur
            UserEntity updatedUser = userImplement.updateUserWithRoleDetails(userId, request);

            // Fixer les collections
            userImplement.fixAllRoleSpecificCollections();

            Map<String, Object> response = new HashMap<>();
            response.put("message", "Profil mis à jour avec succès");
            response.put("user", updatedUser);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new MessageResponse("Erreur: " + e.getMessage()));
        }
    }

    // Dans UserController.java - Ajouter cette méthode

    /**
     * Récupérer les coaches par spécialité pour le staff (accessible par STAFF)
     */
    @GetMapping("/coaches/by-specialty/{specialty}")
    @PreAuthorize("hasRole('STAFF') or hasRole('ADMIN')")
    public ResponseEntity<List<Coach>> getCoachesBySpecialtyForStaff(@PathVariable String specialty) {
        try {
            List<Coach> coaches = userImplement.getCoachesBySpecialty(specialty);
            return ResponseEntity.ok(coaches);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/debug-password/{email}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> debugPassword(@PathVariable String email, @RequestParam String password) {
        try {
            UserEntity user = userImplement.getUserByEmail(email);
            boolean matches = passwordEncoder.matches(password, user.getMotDePass());

            Map<String, Object> debug = new HashMap<>();
            debug.put("email", email);
            debug.put("passwordLength", password.length());
            debug.put("passwordChars", password.chars().mapToObj(c -> (char)c + "(" + c + ")").reduce("", (a,b) -> a + b));
            debug.put("storedHash", user.getMotDePass());
            debug.put("hashStartsWith", user.getMotDePass().substring(0, Math.min(20, user.getMotDePass().length())));
            debug.put("passwordMatches", matches);

            return ResponseEntity.ok(debug);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }
}