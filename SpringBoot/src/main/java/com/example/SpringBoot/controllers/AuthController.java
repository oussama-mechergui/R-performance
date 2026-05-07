package com.example.SpringBoot.controllers;

import com.example.SpringBoot.entities.*;
import com.example.SpringBoot.payload.request.LoginRequest;
import com.example.SpringBoot.payload.response.JwtResponse;
import com.example.SpringBoot.payload.response.MessageResponse;
import com.example.SpringBoot.repositories.*;
import com.example.SpringBoot.security.JwtUtils;
import com.example.SpringBoot.security.UserDetailsImpl;
import com.example.SpringBoot.serviceImplement.UserImplement;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;


@RestController
@RequestMapping("/auth")
public class AuthController {

    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);

    @Autowired
    AuthenticationManager authenticationManager;

    @Autowired
    UserRepo userRepo;

    @Autowired
    AdminRepo adminRepo;

    @Autowired
    AthleteRepo athleteRepo;

    @Autowired
    CoachRepo coachRepo;

    @Autowired
    StaffMedicalRepo staffRepo;

    @Autowired
    PasswordEncoder encoder;

    @Autowired
    JwtUtils jwtUtils;

    @Autowired
    private UserImplement userImplement;

    @PostMapping("/login")
    public ResponseEntity<?> authenticateUser(@Valid @RequestBody LoginRequest loginRequest) {
        try {
            String rawEmail = loginRequest.getEmail();
            String rawPassword = loginRequest.getPassword();

            String email = rawEmail != null ? rawEmail.trim().toLowerCase() : null;
            String password = rawPassword != null ? rawPassword : null;

            logger.info("=== LOGIN ATTEMPT ===");
            logger.info("Email: {}", email);
            logger.info("Password length: {}", password != null ? password.length() : 0);

            if (email == null || password == null) {
                return ResponseEntity
                        .status(HttpStatus.UNAUTHORIZED)
                        .body(new MessageResponse("Email and password are required"));
            }

            UserEntity user = userRepo.findByEmail(email).orElse(null);

            if (user == null) {
                logger.warn("User not found: {}", email);
                return ResponseEntity
                        .status(HttpStatus.UNAUTHORIZED)
                        .body(new MessageResponse("User not found"));
            }

            if (!user.isActive()) {
                logger.warn("Account inactive: {}", email);
                return ResponseEntity
                        .status(HttpStatus.UNAUTHORIZED)
                        .body(new MessageResponse("Account is deactivated"));
            }

            // Direct password check
            boolean passwordMatches = encoder.matches(password, user.getMotDePass());
            logger.info("Direct password match: {}", passwordMatches);

            if (!passwordMatches) {
                logger.error("Password mismatch for: {}", email);
                return ResponseEntity
                        .status(HttpStatus.UNAUTHORIZED)
                        .body(new MessageResponse("Invalid password"));
            }

            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, password));

            SecurityContextHolder.getContext().setAuthentication(authentication);
            String jwt = jwtUtils.generateJwtToken(authentication);

            UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();

            logger.info("Login successful: {}", userDetails.getUsername());

            return ResponseEntity.ok(new JwtResponse(jwt,
                    userDetails.getId(),
                    userDetails.getUsername(),
                    userDetails.getEmail(),
                    userDetails.getRole(),
                    userDetails.isActive(),
                    userDetails.isVerifie()));

        } catch (BadCredentialsException e) {
            logger.error("BadCredentialsException: {}", loginRequest.getEmail());
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(new MessageResponse("Invalid password"));
        } catch (DisabledException e) {
            logger.error("Account disabled: {}", loginRequest.getEmail());
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(new MessageResponse("Account is disabled"));
        } catch (Exception e) {
            logger.error("Authentication error: {}", e.getMessage(), e);
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(new MessageResponse("Error: " + e.getMessage()));
        }
    }

    @PostMapping("/create-test-user")
    public ResponseEntity<?> createTestUser() {
        try {
            if (userRepo.findByEmail("test@test.com").isPresent()) {
                return ResponseEntity.ok(new MessageResponse("Test user already exists"));
            }

            Athlete athlete = new Athlete();
            athlete.setNomComplet("Test User");
            athlete.setEmail("test@test.com");
            athlete.setMotDePass(encoder.encode("password123"));
            athlete.setSpecialiteAthlete("Football");
            athlete.setActive(true);
            athlete.setVerifie(true);
            athlete.setRole("ATHLETE");

            int code;
            do {
                code = (int)(Math.random() * 1000000);
            } while(athleteRepo.existsByCodeAthlete(code));
            athlete.setCodeAthlete(code);

            athleteRepo.save(athlete);
            userRepo.save(athlete);

            logger.info("Test user created successfully");
            return ResponseEntity.ok(new MessageResponse("Test user created successfully"));
        } catch (Exception e) {
            logger.error("Error creating test user: {}", e.getMessage());
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new MessageResponse("Error creating test user: " + e.getMessage()));
        }
    }

    @GetMapping("/admin/run-cleanup")
    public ResponseEntity<?> runCleanup() {
        try {
            userImplement.fixAllRoleSpecificCollections();
            return ResponseEntity.ok(Map.of("message", "Cleanup completed successfully"));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/refresh-token")
    public ResponseEntity<?> refreshToken(@RequestParam String email, @RequestParam String password) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email.trim().toLowerCase(), password));

            SecurityContextHolder.getContext().setAuthentication(authentication);
            String jwt = jwtUtils.generateJwtToken(authentication);

            UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();

            return ResponseEntity.ok(new JwtResponse(jwt,
                    userDetails.getId(),
                    userDetails.getUsername(),
                    userDetails.getEmail(),
                    userDetails.getRole(),
                    userDetails.isActive(),
                    userDetails.isVerifie()));

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new MessageResponse("Invalid credentials"));
        }
    }

    // Add this to AuthController.java
    @PostMapping("/fix-user-password")
    public ResponseEntity<?> fixUserPassword(@RequestParam String email, @RequestParam String newPassword) {
        try {
            userImplement.fixUserPasswordDirectly(email, newPassword);
            return ResponseEntity.ok(Map.of("message", "Password fixed for " + email));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }
}