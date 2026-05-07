package com.example.SpringBoot.serviceImplement;

import com.example.SpringBoot.entities.*;
import com.example.SpringBoot.payload.request.UpdateUserRequest;
import com.example.SpringBoot.payload.request.UserCreationRequest;
import com.example.SpringBoot.payload.response.UserWithRoleDetailsDTO;
import com.example.SpringBoot.repositories.*;
import com.example.SpringBoot.services.UserInterface;
import com.example.SpringBoot.utils.EmailTemplateUtil;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.stereotype.Service;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.core.io.ClassPathResource;

import jakarta.mail.internet.MimeMessage;
import java.util.*;

@Service
public class UserImplement implements UserInterface {


    // Dans UserImplement.java - Ajouter ces injections
    @Autowired
    private ConseilRepo conseilRepo;

    @Autowired
    private DashboardRepo dashboardRepo;

    @Autowired
    private MesureTemporelleRepo mesureRepo;

    @Autowired
    private PerformanceRepo performanceRepo;

    @Autowired
    private RapportRepo rapportRepo;

    @Autowired
    private SeanceEntrainementRepo seanceRepo;

    @Autowired
    private AthleteRepo athleteRepo;

    @Autowired
    private CoachRepo coachRepo;

    @Autowired
    private StaffMedicalRepo staffRepo;

    @Autowired
    private UserRepo userRepo;

    @Autowired
    private AdminRepo adminRepo;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JavaMailSender mailSender;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Value("${app.jwtSecret}")
    private String jwtSecret;

    private Map<String, String> verificationCodes = new HashMap<>();

    // ==================== AUTOMATIC PASSWORD FIX ON STARTUP ====================

    @EventListener(ApplicationReadyEvent.class)
    public void fixAllPasswordsOnStartup() {
        System.out.println("========================================");
        System.out.println("=== AUTOMATIC PASSWORD FIX ON STARTUP ===");
        System.out.println("========================================");

        try {
            List<UserEntity> allUsers = userRepo.findAll();
            int fixedCount = 0;
            int alreadyEncodedCount = 0;
            int emptyPasswordCount = 0;

            for (UserEntity user : allUsers) {
                String currentPassword = user.getMotDePass();

                if (currentPassword == null || currentPassword.isEmpty()) {
                    System.out.println("⚠️ WARNING: User " + user.getEmail() + " has empty password!");
                    emptyPasswordCount++;
                    continue;
                }

                // Check if password is NOT already BCrypt encoded
                // BCrypt encoded passwords start with $2a$, $2b$, or $2y$
                boolean isAlreadyEncoded = currentPassword.matches("^\\$2[aby]\\$.*$");

                if (!isAlreadyEncoded) {
                    System.out.println("🔧 Fixing password for user: " + user.getEmail());
                    System.out.println("   Old password format: " + currentPassword.substring(0, Math.min(20, currentPassword.length())) + "...");

                    // Re-encode the plain text password
                    String encodedPassword = passwordEncoder.encode(currentPassword);
                    user.setMotDePass(encodedPassword);
                    userRepo.save(user);
                    fixedCount++;

                    System.out.println("   ✅ Password fixed for: " + user.getEmail());
                } else {
                    alreadyEncodedCount++;
                }
            }

            System.out.println("========================================");
            System.out.println("=== PASSWORD FIX SUMMARY ===");
            System.out.println("✅ Fixed passwords: " + fixedCount);
            System.out.println("✅ Already encoded: " + alreadyEncodedCount);
            System.out.println("⚠️ Empty passwords: " + emptyPasswordCount);
            System.out.println("========================================");

            // Also fix role-specific collections to remove email fields
            ensureNoEmailInRoleCollections();

        } catch (Exception e) {
            System.err.println("❌ Error in automatic password fix: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // Optional: Also fix on each user creation/update to ensure no plain text passwords
    private String ensureEncodedPassword(String rawPassword) {
        if (rawPassword == null) return null;

        // If already encoded, return as is
        if (rawPassword.matches("^\\$2[aby]\\$.*$")) {
            return rawPassword;
        }

        // Otherwise encode it
        return passwordEncoder.encode(rawPassword);
    }

    @Override
    public UserEntity createUser(UserCreationRequest request) {
        throw new UnsupportedOperationException("Use register method in UserController instead");
    }

    @Override
    public UserEntity getUserById(String id) {
        return userRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + id));
    }

    @Override
    public List<UserEntity> getAllUsers() {
        return userRepo.findAll();
    }

    @Override
    public UserEntity getUserByEmail(String email) {
        return userRepo.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found with email: " + email));
    }

    @Override
    public UserEntity changeUserRole(String id, String newRole) {
        UserEntity user = getUserById(id);
        String oldRole = user.getRole();
        user.setRole(newRole);

        UserEntity savedUser = userRepo.save(user);
        handleRoleChange(savedUser, oldRole, newRole);

        return savedUser;
    }

    private void handleRoleChange(UserEntity user, String oldRole, String newRole) {
        // Remove from old role collection
        if (!"PENDING".equals(oldRole) && !oldRole.equals(newRole)) {
            switch (oldRole) {
                case "ATHLETE":
                    athleteRepo.deleteById(user.getId());
                    break;
                case "COACH":
                    coachRepo.deleteById(user.getId());
                    break;
                case "STAFF":
                    staffRepo.deleteById(user.getId());
                    break;
                case "ADMIN":
                    adminRepo.deleteById(user.getId());
                    break;
            }
        }

        // Add to new role collection - ONLY set ID and role-specific fields
        if (!"PENDING".equals(newRole)) {
            switch (newRole) {
                case "ATHLETE":
                    Athlete athlete = new Athlete();
                    athlete.setId(user.getId());
                    athlete.setSpecialiteAthlete("");  // Will be filled later
                    int code;
                    do {
                        code = (int)(Math.random() * 1000000);
                    } while(athleteRepo.existsByCodeAthlete(code));
                    athlete.setCodeAthlete(code);
                    athleteRepo.save(athlete);
                    break;

                case "COACH":
                    Coach coach = new Coach();
                    coach.setId(user.getId());
                    coach.setSpecialiteCoach("");
                    coachRepo.save(coach);
                    break;

                case "STAFF":
                    StaffMedical staff = new StaffMedical();
                    staff.setId(user.getId());
                    staff.setSpecialiteStaff("");
                    staffRepo.save(staff);
                    break;

                case "ADMIN":
                    Admin admin = new Admin();
                    admin.setId(user.getId());
                    adminRepo.save(admin);
                    break;
            }
        }
    }

    private void copyUserFieldsWithoutEmail(UserEntity source, UserEntity target) {
        target.setId(source.getId());
        target.setNomComplet(source.getNomComplet());
        // NE PAS copier l'email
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
    }

    @Override
    public List<UserEntity> getUsersByRole(String role) {
        return userRepo.findByRole(role);
    }

    @Override
    public UserEntity activateUser(String id) {
        UserEntity user = getUserById(id);
        user.setActive(true);
        UserEntity savedUser = userRepo.save(user);
        sendAccountActivatedEmail(user.getEmail());
        return savedUser;
    }

    @Override
    public UserEntity deactivateUser(String id) {
        UserEntity user = getUserById(id);
        user.setActive(false);
        UserEntity savedUser = userRepo.save(user);
        sendAccountDeactivatedEmail(user.getEmail());
        return savedUser;
    }

    @Override
    public Athlete getAthleteDetails(String userId) {
        // Get athlete from role-specific collection
        Athlete athlete = athleteRepo.findById(userId)
                .orElseThrow(() -> new RuntimeException("Athlete not found with id: " + userId));

        // Get user from users collection to get common fields
        UserEntity user = userRepo.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));

        // Create enriched athlete with data from both collections
        Athlete enrichedAthlete = new Athlete();

        // Copy role-specific fields from athlete
        enrichedAthlete.setId(athlete.getId());
        enrichedAthlete.setSpecialiteAthlete(athlete.getSpecialiteAthlete());
        enrichedAthlete.setCodeAthlete(athlete.getCodeAthlete());
        enrichedAthlete.setCoachId(athlete.getCoachId());

        // Copy common fields from users collection
        enrichedAthlete.setNomComplet(user.getNomComplet());
        enrichedAthlete.setEmail(user.getEmail());
        enrichedAthlete.setMotDePass(user.getMotDePass());
        enrichedAthlete.setActive(user.isActive());
        enrichedAthlete.setVerifie(user.isVerifie());
        enrichedAthlete.setRole(user.getRole());
        enrichedAthlete.setImageUrl(user.getImageUrl());
        enrichedAthlete.setImagePublicId(user.getImagePublicId());
        enrichedAthlete.setDocumentUrl(user.getDocumentUrl());
        enrichedAthlete.setDocumentPublicId(user.getDocumentPublicId());
        enrichedAthlete.setDocumentVerified(user.isDocumentVerified());
        enrichedAthlete.setDocumentName(user.getDocumentName());
        enrichedAthlete.setDocumentUploadDate(user.getDocumentUploadDate());

        return enrichedAthlete;
    }

    @Override
    public Coach getCoachDetails(String userId) {
        return coachRepo.findById(userId)
                .orElseThrow(() -> new RuntimeException("Coach not found with id: " + userId));
    }

    @Override
    public StaffMedical getStaffDetails(String userId) {
        return staffRepo.findById(userId)
                .orElseThrow(() -> new RuntimeException("Staff not found with id: " + userId));
    }

    @Override
    public UserEntity updateUserProfileImage(String id, String imageUrl, String imagePublicId) {
        UserEntity user = getUserById(id);
        user.setImageUrl(imageUrl);
        user.setImagePublicId(imagePublicId);
        return userRepo.save(user);
    }

    @Override
    public UserEntity updateUserDocument(String id, String documentUrl, String documentPublicId, String documentName) {
        UserEntity user = getUserById(id);
        user.setDocumentUrl(documentUrl);
        user.setDocumentPublicId(documentPublicId);
        user.setDocumentName(documentName);
        if (documentUrl != null && !documentUrl.isEmpty()) {
            user.setDocumentUploadDate(new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date()));
            user.setDocumentVerified(false);
        } else {
            user.setDocumentUploadDate(null);
            user.setDocumentVerified(false);
        }
        return userRepo.save(user);
    }

    @Override
    public UserEntity updateUser(String id, UserEntity user) {
        UserEntity existing = userRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + id));

        existing.setNomComplet(user.getNomComplet());
        existing.setEmail(user.getEmail());
        existing.setActive(user.isActive());
        existing.setVerifie(user.isVerifie());

        if (user.getMotDePass() != null && !user.getMotDePass().isEmpty()) {
            existing.setMotDePass(passwordEncoder.encode(user.getMotDePass()));
        }

        if (user.getImageUrl() != null) {
            existing.setImageUrl(user.getImageUrl());
            existing.setImagePublicId(user.getImagePublicId());
        }

        if (user.getDocumentUrl() != null) {
            existing.setDocumentUrl(user.getDocumentUrl());
            existing.setDocumentPublicId(user.getDocumentPublicId());
            existing.setDocumentName(user.getDocumentName());
            existing.setDocumentUploadDate(user.getDocumentUploadDate());
            existing.setDocumentVerified(user.isDocumentVerified());
        }

        return userRepo.save(existing);
    }

    @Override
    public Map<String, Object> getUserDocument(String id) {
        UserEntity user = getUserById(id);
        Map<String, Object> documentInfo = new HashMap<>();
        documentInfo.put("documentUrl", user.getDocumentUrl());
        documentInfo.put("documentName", user.getDocumentName());
        documentInfo.put("documentVerified", user.isDocumentVerified());
        documentInfo.put("documentUploadDate", user.getDocumentUploadDate());
        return documentInfo;
    }

    @Override
    public void sendVerificationCode(String email) {
        String code = generateCode();
        verificationCodes.put(email, code);

        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

            helper.setTo(email);
            helper.setSubject("Code de vérification - SPORT PLATFORM");

            String htmlContent = EmailTemplateUtil.getVerificationCodeEmail(code);
            helper.setText(htmlContent, true);

            addLogoInline(helper);

            mailSender.send(mimeMessage);
            System.out.println("Verification email sent successfully to: " + email);

        } catch (Exception e) {
            e.printStackTrace();
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(email);
            message.setSubject("Code de vérification SPORT PLATFORM");
            message.setText("Votre code de vérification est : " + code);
            mailSender.send(message);
        }
    }

    @Override
    public UserEntity verifyCode(String email, String code) {
        String savedCode = verificationCodes.get(email);

        if (savedCode != null && savedCode.equals(code)) {
            verificationCodes.remove(email);
            UserEntity user = getUserByEmail(email);
            user.setVerifie(true);
            return userRepo.save(user);
        } else {
            throw new RuntimeException("Code incorrect");
        }
    }

    @Override
    public String generateResetToken(String email) {
        UserEntity user = getUserByEmail(email);
        return Jwts.builder()
                .setSubject(user.getEmail())
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + 900000))
                .signWith(SignatureAlgorithm.HS512, jwtSecret)
                .compact();
    }

    @Override
    public void resetPassword(String email, String newPassword) {
        UserEntity user = getUserByEmail(email);
        user.setMotDePass(passwordEncoder.encode(newPassword));
        userRepo.save(user);
    }

    @Override
    public void sendPasswordResetEmail(String email, String resetLink) {
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

            helper.setTo(email);
            helper.setSubject("Réinitialisation de mot de passe - SPORT PLATFORM");

            String htmlContent = EmailTemplateUtil.getPasswordResetEmail(resetLink);
            helper.setText(htmlContent, true);

            addLogoInline(helper);

            mailSender.send(mimeMessage);
        } catch (Exception e) {
            e.printStackTrace();
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(email);
            message.setSubject("Réinitialisation de mot de passe - SPORT PLATFORM");
            message.setText("Cliquez sur ce lien pour réinitialiser votre mot de passe : " + resetLink);
            mailSender.send(message);
        }
    }

    private String generateCode() {
        Random r = new Random();
        int num = 100000 + r.nextInt(900000);
        return String.valueOf(num);
    }

    private void addLogoInline(MimeMessageHelper helper) throws Exception {
        try {
            ClassPathResource imageResource = new ClassPathResource("static/images/iconlogin0.png");
            helper.addInline("logoImage", imageResource, "image/png");
        } catch (Exception e) {
            System.out.println("Failed to add logo to email: " + e.getMessage());
        }
    }

    public void sendAccountActivatedEmail(String email) {
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

            helper.setTo(email);
            helper.setSubject("Activation de votre compte - SPORT PLATFORM");

            String htmlContent = EmailTemplateUtil.getAccountActivatedEmail();
            helper.setText(htmlContent, true);

            addLogoInline(helper);

            mailSender.send(mimeMessage);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void sendAccountDeactivatedEmail(String email) {
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

            helper.setTo(email);
            helper.setSubject("Désactivation de votre compte - SPORT PLATFORM");

            String htmlContent = EmailTemplateUtil.getAccountDeactivatedEmail();
            helper.setText(htmlContent, true);

            addLogoInline(helper);

            mailSender.send(mimeMessage);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void sendAccountDeletedEmail(String email) {
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

            helper.setTo(email);
            helper.setSubject("Suppression de votre compte - SPORT PLATFORM");

            String htmlContent = EmailTemplateUtil.getAccountDeletedEmail();
            helper.setText(htmlContent, true);

            addLogoInline(helper);

            mailSender.send(mimeMessage);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void fixAllRoleSpecificCollections() {
        try {
            List<String> collections = Arrays.asList("athletes", "coachs", "staff_medical", "admins");

            for (String collection : collections) {
                try {
                    Update removeEmail = new Update().unset("email");
                    mongoTemplate.updateMulti(new Query(), removeEmail, collection);

                    try {
                        mongoTemplate.getCollection(collection).dropIndex("email_1");
                        System.out.println("Dropped email index from " + collection);
                    } catch (Exception e) {
                        System.out.println("No email index to drop in " + collection + ": " + e.getMessage());
                    }

                    List<String> fieldsToRemove = Arrays.asList("verifie", "active", "documentVerified",
                            "nomComplet", "motDePass", "imageUrl", "imagePublicId", "email",
                            "documentUrl", "documentPublicId", "documentName", "documentUploadDate", "role");

                    for (String field : fieldsToRemove) {
                        try {
                            Update update = new Update().unset(field);
                            mongoTemplate.updateMulti(new Query(), update, collection);
                        } catch (Exception e) {
                            System.err.println("Error unsetting field " + field + " in " + collection + ": " + e.getMessage());
                        }
                    }

                    System.out.println("Cleaned collection: " + collection);
                } catch (Exception e) {
                    System.err.println("Error cleaning collection " + collection + ": " + e.getMessage());
                }
            }

            System.out.println("All unwanted fields removed from role-specific collections!");
        } catch (Exception e) {
            System.err.println("Error in fixAllRoleSpecificCollections: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Supprimer toutes les assignations d'un coach aux athlètes
     */
    private void removeCoachAssignments(String coachId) {
        try {
            System.out.println("=== REMOVING COACH ASSIGNMENTS ===");
            System.out.println("Looking for athletes with coachId: " + coachId);

            List<Athlete> assignedAthletes = athleteRepo.findByCoachId(coachId);

            System.out.println("Found " + assignedAthletes.size() + " athletes assigned to this coach");

            if (!assignedAthletes.isEmpty()) {
                for (Athlete athlete : assignedAthletes) {
                    System.out.println("  - Athlete ID: " + athlete.getId() + ", Name: " + athlete.getNomComplet());
                }

                for (Athlete athlete : assignedAthletes) {
                    athlete.setCoachId(null);
                    athleteRepo.save(athlete);
                    System.out.println("  ✅ Removed coach from athlete: " + athlete.getId() + " (" + athlete.getNomComplet() + ")");
                }
                System.out.println("✅ All coach assignments removed successfully");
            } else {
                System.out.println("No athletes found assigned to coach: " + coachId);
            }
        } catch (Exception e) {
            System.err.println("ERROR removing coach assignments: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Supprimer toutes les assignations d'un staff aux coaches
     */
    private void removeStaffAssignments(String staffId) {
        try {
            System.out.println("=== REMOVING STAFF ASSIGNMENTS ===");
            System.out.println("Looking for coaches with staffId: " + staffId);

            List<Coach> allCoaches = coachRepo.findAll();
            List<Coach> assignedCoaches = new ArrayList<>();

            for (Coach coach : allCoaches) {
                if (staffId.equals(coach.getStaffId())) {
                    assignedCoaches.add(coach);
                }
            }

            System.out.println("Found " + assignedCoaches.size() + " coaches assigned to this staff");

            if (!assignedCoaches.isEmpty()) {
                for (Coach coach : assignedCoaches) {
                    System.out.println("  - Coach ID: " + coach.getId() + ", Name: " + coach.getNomComplet());
                }

                for (Coach coach : assignedCoaches) {
                    coach.setStaffId(null);
                    coachRepo.save(coach);
                    System.out.println("  ✅ Removed staff from coach: " + coach.getId() + " (" + coach.getNomComplet() + ")");
                }
                System.out.println("✅ All staff assignments removed successfully");
            } else {
                System.out.println("No coaches found assigned to staff: " + staffId);
            }
        } catch (Exception e) {
            System.err.println("ERROR removing staff assignments: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Mettre à jour un utilisateur avec ses détails spécifiques au rôle
     * Cette méthode vérifie si la spécialité a changé pour un coach ou un staff
     * et supprime les assignations en conséquence
     */
    public UserEntity updateUserWithRoleDetails(String userId, UpdateUserRequest request) {
        System.out.println("========================================");
        System.out.println("=== UPDATE USER WITH ROLE DETAILS ===");
        System.out.println("User ID: " + userId);

        // 1. Update the user in users collection
        UserEntity user = getUserById(userId);
        String userRole = user.getRole();
        String currentEmail = user.getEmail();

        System.out.println("User role: " + userRole);
        System.out.println("Current email: " + currentEmail);

        // Vérifier l'unicité de l'email si un nouvel email est fourni et différent
        if (request.getEmail() != null && !request.getEmail().equals(currentEmail)) {
            // Vérifier si l'email existe déjà dans la base
            if (userRepo.existsByEmail(request.getEmail())) {
                throw new RuntimeException("Cet email est déjà utilisé par un autre compte. Veuillez choisir un email différent.");
            }
            user.setEmail(request.getEmail());
            System.out.println("Email updated from '" + currentEmail + "' to '" + request.getEmail() + "'");
        }

        if (request.getNomComplet() != null) {
            user.setNomComplet(request.getNomComplet());
        }
        if (request.getMotDePass() != null && !request.getMotDePass().isEmpty()) {
            user.setMotDePass(passwordEncoder.encode(request.getMotDePass()));
        }

        UserEntity savedUser = userRepo.save(user);

        // 2. Update role-specific collection based on user's role
        boolean specialtyChanged = false;

        switch (userRole) {
            case "ATHLETE":
                Athlete athlete = athleteRepo.findById(userId)
                        .orElseThrow(() -> new RuntimeException("Athlete not found"));

                // Vérifier si la spécialité de l'athlète a changé
                String oldAthleteSpecialty = athlete.getSpecialiteAthlete();
                String newAthleteSpecialty = request.getSpecialiteAthlete();

                if (newAthleteSpecialty != null && !newAthleteSpecialty.equals(oldAthleteSpecialty)) {
                    specialtyChanged = true;
                    System.out.println("!!! ATHLETE SPECIALTY CHANGED !!!");
                    System.out.println("Old specialty: '" + oldAthleteSpecialty + "'");
                    System.out.println("New specialty: '" + newAthleteSpecialty + "'");

                    // Si la spécialité de l'athlète change, supprimer son coach assigné
                    if (athlete.getCoachId() != null) {
                        System.out.println("Removing coach assignment from athlete: " + userId);
                        athlete.setCoachId(null);
                    }
                }

                if (request.getSpecialiteAthlete() != null) {
                    athlete.setSpecialiteAthlete(request.getSpecialiteAthlete());
                }
                if (request.getCodeAthlete() != null) {
                    athlete.setCodeAthlete(request.getCodeAthlete());
                }
                if (request.getCoachId() != null) {
                    athlete.setCoachId(request.getCoachId());
                }

                athleteRepo.save(athlete);
                break;

            case "COACH":
                Coach coach = coachRepo.findById(userId)
                        .orElseThrow(() -> new RuntimeException("Coach not found"));

                // Vérifier si la spécialité du coach a changé
                String oldCoachSpecialty = coach.getSpecialiteCoach();
                String newCoachSpecialty = request.getSpecialiteCoach();

                System.out.println("Existing coach specialty: '" + oldCoachSpecialty + "'");
                System.out.println("New coach specialty: '" + newCoachSpecialty + "'");

                if (newCoachSpecialty != null && !newCoachSpecialty.equals(oldCoachSpecialty)) {
                    specialtyChanged = true;
                    System.out.println("!!! COACH SPECIALTY CHANGED !!!");
                    System.out.println("Old specialty: '" + oldCoachSpecialty + "'");
                    System.out.println("New specialty: '" + newCoachSpecialty + "'");

                    // Si la spécialité du coach change, supprimer toutes ses assignations aux athlètes
                    removeCoachAssignments(userId);

                    // Également supprimer l'assignation du staff si la spécialité ne correspond plus
                    if (coach.getStaffId() != null) {
                        StaffMedical staff = staffRepo.findById(coach.getStaffId()).orElse(null);
                        if (staff != null && !staff.getSpecialiteStaff().equalsIgnoreCase(newCoachSpecialty)) {
                            System.out.println("Removing staff assignment from coach (specialty mismatch)");
                            coach.setStaffId(null);
                        }
                    }
                }

                if (request.getSpecialiteCoach() != null) {
                    coach.setSpecialiteCoach(request.getSpecialiteCoach());
                }

                coachRepo.save(coach);
                break;

            case "STAFF":
                StaffMedical staff = staffRepo.findById(userId)
                        .orElseThrow(() -> new RuntimeException("Staff not found"));

                // Vérifier si la spécialité du staff a changé
                String oldStaffSpecialty = staff.getSpecialiteStaff();
                String newStaffSpecialty = request.getSpecialiteStaff();

                System.out.println("Existing staff specialty: '" + oldStaffSpecialty + "'");
                System.out.println("New staff specialty: '" + newStaffSpecialty + "'");

                if (newStaffSpecialty != null && !newStaffSpecialty.equals(oldStaffSpecialty)) {
                    specialtyChanged = true;
                    System.out.println("!!! STAFF SPECIALTY CHANGED !!!");
                    System.out.println("Old specialty: '" + oldStaffSpecialty + "'");
                    System.out.println("New specialty: '" + newStaffSpecialty + "'");

                    // Si la spécialité du staff change, supprimer toutes ses assignations aux coaches
                    removeStaffAssignments(userId);
                }

                if (request.getSpecialiteStaff() != null) {
                    staff.setSpecialiteStaff(request.getSpecialiteStaff());
                }

                staffRepo.save(staff);
                break;

            case "ADMIN":
                // No specific fields to update for Admin
                break;

            default:
                break;
        }

        // Nettoyer les collections après modification
        if (specialtyChanged) {
            System.out.println("Specialty changed - cleaning up assignments...");
            ensureNoEmailInRoleCollections();
        }

        System.out.println("=== UPDATE COMPLETED ===");
        System.out.println("========================================");

        return savedUser;
    }

    public List<UserEntity> getAllUsersWithRoleDetails() {
        List<UserEntity> allUsers = userRepo.findAll();
        List<UserEntity> enrichedUsers = new ArrayList<>();

        for (UserEntity user : allUsers) {
            String role = user.getRole();

            switch (role) {
                case "ATHLETE":
                    try {
                        Athlete athlete = athleteRepo.findById(user.getId()).orElse(null);
                        if (athlete != null) {
                            Athlete enrichedAthlete = new Athlete();
                            enrichedAthlete.setId(user.getId());
                            enrichedAthlete.setNomComplet(user.getNomComplet());
                            enrichedAthlete.setEmail(user.getEmail());
                            enrichedAthlete.setMotDePass(user.getMotDePass());
                            enrichedAthlete.setActive(user.isActive());
                            enrichedAthlete.setVerifie(user.isVerifie());
                            enrichedAthlete.setImageUrl(user.getImageUrl());
                            enrichedAthlete.setImagePublicId(user.getImagePublicId());
                            enrichedAthlete.setDocumentUrl(user.getDocumentUrl());
                            enrichedAthlete.setDocumentPublicId(user.getDocumentPublicId());
                            enrichedAthlete.setDocumentVerified(user.isDocumentVerified());
                            enrichedAthlete.setDocumentName(user.getDocumentName());
                            enrichedAthlete.setDocumentUploadDate(user.getDocumentUploadDate());
                            enrichedAthlete.setRole(user.getRole());
                            enrichedAthlete.setSpecialiteAthlete(athlete.getSpecialiteAthlete());
                            enrichedAthlete.setCodeAthlete(athlete.getCodeAthlete());
                            enrichedAthlete.setCoachId(athlete.getCoachId());
                            enrichedUsers.add(enrichedAthlete);
                        } else {
                            Athlete enrichedAthlete = new Athlete();
                            enrichedAthlete.setId(user.getId());
                            enrichedAthlete.setNomComplet(user.getNomComplet());
                            enrichedAthlete.setEmail(user.getEmail());
                            enrichedAthlete.setMotDePass(user.getMotDePass());
                            enrichedAthlete.setActive(user.isActive());
                            enrichedAthlete.setVerifie(user.isVerifie());
                            enrichedAthlete.setImageUrl(user.getImageUrl());
                            enrichedAthlete.setImagePublicId(user.getImagePublicId());
                            enrichedAthlete.setDocumentUrl(user.getDocumentUrl());
                            enrichedAthlete.setDocumentPublicId(user.getDocumentPublicId());
                            enrichedAthlete.setDocumentVerified(user.isDocumentVerified());
                            enrichedAthlete.setDocumentName(user.getDocumentName());
                            enrichedAthlete.setDocumentUploadDate(user.getDocumentUploadDate());
                            enrichedAthlete.setRole(user.getRole());
                            enrichedUsers.add(enrichedAthlete);
                        }
                    } catch (Exception e) {
                        System.err.println("Error enriching athlete " + user.getId() + ": " + e.getMessage());
                        enrichedUsers.add(user);
                    }
                    break;

                case "COACH":
                    try {
                        Coach coach = coachRepo.findById(user.getId()).orElse(null);
                        if (coach != null) {
                            Coach enrichedCoach = new Coach();
                            enrichedCoach.setId(user.getId());
                            enrichedCoach.setNomComplet(user.getNomComplet());
                            enrichedCoach.setEmail(user.getEmail());
                            enrichedCoach.setMotDePass(user.getMotDePass());
                            enrichedCoach.setActive(user.isActive());
                            enrichedCoach.setVerifie(user.isVerifie());
                            enrichedCoach.setImageUrl(user.getImageUrl());
                            enrichedCoach.setImagePublicId(user.getImagePublicId());
                            enrichedCoach.setDocumentUrl(user.getDocumentUrl());
                            enrichedCoach.setDocumentPublicId(user.getDocumentPublicId());
                            enrichedCoach.setDocumentVerified(user.isDocumentVerified());
                            enrichedCoach.setDocumentName(user.getDocumentName());
                            enrichedCoach.setDocumentUploadDate(user.getDocumentUploadDate());
                            enrichedCoach.setRole(user.getRole());
                            enrichedCoach.setSpecialiteCoach(coach.getSpecialiteCoach());
                            enrichedUsers.add(enrichedCoach);
                        } else {
                            Coach enrichedCoach = new Coach();
                            enrichedCoach.setId(user.getId());
                            enrichedCoach.setNomComplet(user.getNomComplet());
                            enrichedCoach.setEmail(user.getEmail());
                            enrichedCoach.setMotDePass(user.getMotDePass());
                            enrichedCoach.setActive(user.isActive());
                            enrichedCoach.setVerifie(user.isVerifie());
                            enrichedCoach.setImageUrl(user.getImageUrl());
                            enrichedCoach.setImagePublicId(user.getImagePublicId());
                            enrichedCoach.setDocumentUrl(user.getDocumentUrl());
                            enrichedCoach.setDocumentPublicId(user.getDocumentPublicId());
                            enrichedCoach.setDocumentVerified(user.isDocumentVerified());
                            enrichedCoach.setDocumentName(user.getDocumentName());
                            enrichedCoach.setDocumentUploadDate(user.getDocumentUploadDate());
                            enrichedCoach.setRole(user.getRole());
                            enrichedUsers.add(enrichedCoach);
                        }
                    } catch (Exception e) {
                        System.err.println("Error enriching coach " + user.getId() + ": " + e.getMessage());
                        enrichedUsers.add(user);
                    }
                    break;

                case "STAFF":
                    try {
                        StaffMedical staff = staffRepo.findById(user.getId()).orElse(null);
                        if (staff != null) {
                            StaffMedical enrichedStaff = new StaffMedical();
                            enrichedStaff.setId(user.getId());
                            enrichedStaff.setNomComplet(user.getNomComplet());
                            enrichedStaff.setEmail(user.getEmail());
                            enrichedStaff.setMotDePass(user.getMotDePass());
                            enrichedStaff.setActive(user.isActive());
                            enrichedStaff.setVerifie(user.isVerifie());
                            enrichedStaff.setImageUrl(user.getImageUrl());
                            enrichedStaff.setImagePublicId(user.getImagePublicId());
                            enrichedStaff.setDocumentUrl(user.getDocumentUrl());
                            enrichedStaff.setDocumentPublicId(user.getDocumentPublicId());
                            enrichedStaff.setDocumentVerified(user.isDocumentVerified());
                            enrichedStaff.setDocumentName(user.getDocumentName());
                            enrichedStaff.setDocumentUploadDate(user.getDocumentUploadDate());
                            enrichedStaff.setRole(user.getRole());
                            enrichedStaff.setSpecialiteStaff(staff.getSpecialiteStaff());
                            enrichedUsers.add(enrichedStaff);
                        } else {
                            StaffMedical enrichedStaff = new StaffMedical();
                            enrichedStaff.setId(user.getId());
                            enrichedStaff.setNomComplet(user.getNomComplet());
                            enrichedStaff.setEmail(user.getEmail());
                            enrichedStaff.setMotDePass(user.getMotDePass());
                            enrichedStaff.setActive(user.isActive());
                            enrichedStaff.setVerifie(user.isVerifie());
                            enrichedStaff.setImageUrl(user.getImageUrl());
                            enrichedStaff.setImagePublicId(user.getImagePublicId());
                            enrichedStaff.setDocumentUrl(user.getDocumentUrl());
                            enrichedStaff.setDocumentPublicId(user.getDocumentPublicId());
                            enrichedStaff.setDocumentVerified(user.isDocumentVerified());
                            enrichedStaff.setDocumentName(user.getDocumentName());
                            enrichedStaff.setDocumentUploadDate(user.getDocumentUploadDate());
                            enrichedStaff.setRole(user.getRole());
                            enrichedUsers.add(enrichedStaff);
                        }
                    } catch (Exception e) {
                        System.err.println("Error enriching staff " + user.getId() + ": " + e.getMessage());
                        enrichedUsers.add(user);
                    }
                    break;

                case "ADMIN":
                    try {
                        Admin admin = adminRepo.findById(user.getId()).orElse(null);
                        if (admin != null) {
                            Admin enrichedAdmin = new Admin();
                            enrichedAdmin.setId(user.getId());
                            enrichedAdmin.setNomComplet(user.getNomComplet());
                            enrichedAdmin.setEmail(user.getEmail());
                            enrichedAdmin.setMotDePass(user.getMotDePass());
                            enrichedAdmin.setActive(user.isActive());
                            enrichedAdmin.setVerifie(user.isVerifie());
                            enrichedAdmin.setImageUrl(user.getImageUrl());
                            enrichedAdmin.setImagePublicId(user.getImagePublicId());
                            enrichedAdmin.setDocumentUrl(user.getDocumentUrl());
                            enrichedAdmin.setDocumentPublicId(user.getDocumentPublicId());
                            enrichedAdmin.setDocumentVerified(user.isDocumentVerified());
                            enrichedAdmin.setDocumentName(user.getDocumentName());
                            enrichedAdmin.setDocumentUploadDate(user.getDocumentUploadDate());
                            enrichedAdmin.setRole(user.getRole());
                            enrichedUsers.add(enrichedAdmin);
                        } else {
                            Admin enrichedAdmin = new Admin();
                            enrichedAdmin.setId(user.getId());
                            enrichedAdmin.setNomComplet(user.getNomComplet());
                            enrichedAdmin.setEmail(user.getEmail());
                            enrichedAdmin.setMotDePass(user.getMotDePass());
                            enrichedAdmin.setActive(user.isActive());
                            enrichedAdmin.setVerifie(user.isVerifie());
                            enrichedAdmin.setImageUrl(user.getImageUrl());
                            enrichedAdmin.setImagePublicId(user.getImagePublicId());
                            enrichedAdmin.setDocumentUrl(user.getDocumentUrl());
                            enrichedAdmin.setDocumentPublicId(user.getDocumentPublicId());
                            enrichedAdmin.setDocumentVerified(user.isDocumentVerified());
                            enrichedAdmin.setDocumentName(user.getDocumentName());
                            enrichedAdmin.setDocumentUploadDate(user.getDocumentUploadDate());
                            enrichedAdmin.setRole(user.getRole());
                            enrichedUsers.add(enrichedAdmin);
                        }
                    } catch (Exception e) {
                        System.err.println("Error enriching admin " + user.getId() + ": " + e.getMessage());
                        enrichedUsers.add(user);
                    }
                    break;

                default:
                    enrichedUsers.add(user);
                    break;
            }
        }

        return enrichedUsers;
    }

    public List<UserWithRoleDetailsDTO> getAllUsersWithRoleDetailsAsDTO() {
        List<UserEntity> allUsers = userRepo.findAll();
        List<UserWithRoleDetailsDTO> enrichedUsers = new ArrayList<>();

        for (UserEntity user : allUsers) {
            UserWithRoleDetailsDTO dto = new UserWithRoleDetailsDTO();

            dto.setId(user.getId());
            dto.setNomComplet(user.getNomComplet());
            dto.setEmail(user.getEmail());
            dto.setMotDePass(user.getMotDePass());
            dto.setActive(user.isActive());
            dto.setVerifie(user.isVerifie());
            dto.setRole(user.getRole());
            dto.setImageUrl(user.getImageUrl());
            dto.setImagePublicId(user.getImagePublicId());
            dto.setDocumentUrl(user.getDocumentUrl());
            dto.setDocumentPublicId(user.getDocumentPublicId());
            dto.setDocumentVerified(user.isDocumentVerified());
            dto.setDocumentName(user.getDocumentName());
            dto.setDocumentUploadDate(user.getDocumentUploadDate());

            switch (user.getRole()) {
                case "ATHLETE":
                    try {
                        athleteRepo.findById(user.getId()).ifPresent(athlete -> {
                            dto.setSpecialiteAthlete(athlete.getSpecialiteAthlete());
                            dto.setCodeAthlete(athlete.getCodeAthlete());
                            dto.setCoachId(athlete.getCoachId());
                        });
                    } catch (Exception e) {
                        System.err.println("Error getting athlete details for " + user.getId() + ": " + e.getMessage());
                    }
                    break;

                case "COACH":
                    try {
                        coachRepo.findById(user.getId()).ifPresent(coach -> {
                            dto.setSpecialiteCoach(coach.getSpecialiteCoach());
                            dto.setStaffId(coach.getStaffId());
                        });
                    } catch (Exception e) {
                        System.err.println("Error getting coach details for " + user.getId() + ": " + e.getMessage());
                    }
                    break;

                case "STAFF":
                    try {
                        staffRepo.findById(user.getId()).ifPresent(staff -> {
                            dto.setSpecialiteStaff(staff.getSpecialiteStaff());
                        });
                    } catch (Exception e) {
                        System.err.println("Error getting staff details for " + user.getId() + ": " + e.getMessage());
                    }
                    break;

                case "ADMIN":
                    break;

                default:
                    break;
            }

            enrichedUsers.add(dto);
        }

        return enrichedUsers;
    }

    //

    public void removeEmailFromRoleCollections() {
        try {
            List<String> collections = Arrays.asList("athletes", "coachs", "staff_medical", "admins");

            for (String collection : collections) {
                try {
                    Query query = new Query();
                    Update update = new Update().unset("email");
                    mongoTemplate.updateMulti(query, update, collection);
                    System.out.println("Removed email field from " + collection);
                } catch (Exception e) {
                    System.err.println("Error removing email from " + collection + ": " + e.getMessage());
                }
            }
        } catch (Exception e) {
            System.err.println("Error in removeEmailFromRoleCollections: " + e.getMessage());
        }
    }

    public void ensureNoEmailInRoleCollections() {
        try {
            List<String> collections = Arrays.asList("athletes", "coachs", "staff_medical", "admins");

            for (String collection : collections) {
                try {
                    List<String> fieldsToRemove = Arrays.asList(
                            "email", "nomComplet", "motDePass", "verifie", "active",
                            "role", "imageUrl", "imagePublicId", "documentUrl",
                            "documentPublicId", "documentVerified", "documentName",
                            "documentUploadDate", "_class"
                    );

                    for (String field : fieldsToRemove) {
                        try {
                            Query query = new Query();
                            Update update = new Update().unset(field);
                            mongoTemplate.updateMulti(query, update, collection);
                        } catch (Exception e) {
                            // Field might not exist, ignore
                        }
                    }

                    try {
                        mongoTemplate.getCollection(collection).dropIndex("email_1");
                    } catch (Exception e) {
                        // Index doesn't exist
                    }

                    System.out.println("✅ Cleaned " + collection);
                } catch (Exception e) {
                    System.err.println("Error cleaning " + collection + ": " + e.getMessage());
                }
            }
        } catch (Exception e) {
            System.err.println("Error in ensureNoEmailInRoleCollections: " + e.getMessage());
        }
    }

    /**
     * Récupérer les coaches par spécialité
     */
    public List<Coach> getCoachesBySpecialty(String specialty) {
        if (specialty == null || specialty.isEmpty()) {
            return new ArrayList<>();
        }

        // Récupérer tous les coaches de la collection coaches
        List<Coach> allCoaches = coachRepo.findAll();
        List<Coach> filteredCoaches = new ArrayList<>();

        for (Coach coach : allCoaches) {
            if (coach.getSpecialiteCoach() != null &&
                    coach.getSpecialiteCoach().equalsIgnoreCase(specialty)) {

                // Enrichir avec les données utilisateur
                try {
                    UserEntity user = userRepo.findById(coach.getId()).orElse(null);
                    if (user != null) {
                        Coach enrichedCoach = new Coach();
                        enrichedCoach.setId(coach.getId());
                        enrichedCoach.setNomComplet(user.getNomComplet());
                        enrichedCoach.setEmail(user.getEmail());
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
                        enrichedCoach.setSpecialiteCoach(coach.getSpecialiteCoach());
                        enrichedCoach.setStaffId(coach.getStaffId());
                        filteredCoaches.add(enrichedCoach);
                    } else {
                        filteredCoaches.add(coach);
                    }
                } catch (Exception e) {
                    filteredCoaches.add(coach);
                }
            }
        }

        return filteredCoaches;
    }

    @Override
    public void deleteUser(String id) {
        UserEntity user = userRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + id));

        // Envoyer l'email de suppression
        sendAccountDeletedEmail(user.getEmail());

        // Supprimer selon le rôle
        switch (user.getRole()) {
            case "ATHLETE":
                deleteAthleteRelatedData(id);
                break;
            case "COACH":
                deleteCoachRelatedData(id);
                break;
            case "STAFF":
                deleteStaffRelatedData(id);
                break;
            case "ADMIN":
                // Admin n'a que la collection users
                break;
            default:
                break;
        }

        // Supprimer de la collection users
        userRepo.deleteById(id);
    }

    /**
     * Supprimer toutes les données liées à un athlète
     */
    private void deleteAthleteRelatedData(String athleteId) {
        System.out.println("=== DELETING ATHLETE RELATED DATA ===");
        System.out.println("Athlete ID: " + athleteId);

        // 1. Supprimer les conseils
        List<Conseil> conseils = conseilRepo.findByAthlete_Id(athleteId);
        if (!conseils.isEmpty()) {
            conseilRepo.deleteAll(conseils);
            System.out.println("Deleted " + conseils.size() + " conseils");
        }

        // 2. Récupérer le dashboard
        Dashboard dashboard = dashboardRepo.findByAthlete_Id(athleteId).orElse(null);
        if (dashboard != null) {
            String dashboardId = dashboard.getIdDashboard();

            // 3. Supprimer les mesures temporelles liées au dashboard
            List<MesureTemporelle> mesures = mesureRepo.findByDashboard_IdDashboard(dashboardId);
            if (!mesures.isEmpty()) {
                mesureRepo.deleteAll(mesures);
                System.out.println("Deleted " + mesures.size() + " mesures temporelles");
            }

            // 4. Supprimer les performances liées au dashboard
            List<Performance> performances = performanceRepo.findByDashboard_IdDashboard(dashboardId);
            if (!performances.isEmpty()) {
                performanceRepo.deleteAll(performances);
                System.out.println("Deleted " + performances.size() + " performances");
            }

            // 5. Supprimer les rapports liés à l'athlète
            List<Rapport> rapports = rapportRepo.findByAthlete_Id(athleteId);
            if (!rapports.isEmpty()) {
                rapportRepo.deleteAll(rapports);
                System.out.println("Deleted " + rapports.size() + " rapports");
            }

            // 6. Supprimer le dashboard
            dashboardRepo.delete(dashboard);
            System.out.println("Deleted dashboard: " + dashboardId);
        }

        // 7. Supprimer les séances où l'athlète est présent (juste retirer l'athlète de la liste)
        List<SeanceEntrainement> seances = seanceRepo.findByAthletes_Id(athleteId);
        for (SeanceEntrainement seance : seances) {
            if (seance.getAthletes() != null) {
                seance.getAthletes().removeIf(a -> athleteId.equals(a.getId()));
                seanceRepo.save(seance);
                System.out.println("Removed athlete from seance: " + seance.getIdSeanceEntrainement());
            }
        }

        // 8. Supprimer l'athlète de la collection athletes
        athleteRepo.deleteById(athleteId);
        System.out.println("Deleted athlete from athletes collection");

        System.out.println("=== ATHLETE RELATED DATA DELETION COMPLETED ===");
    }

    /**
     * Supprimer toutes les données liées à un coach
     */
    private void deleteCoachRelatedData(String coachId) {
        System.out.println("=== DELETING COACH RELATED DATA ===");
        System.out.println("Coach ID: " + coachId);

        // 1. Retirer l'assignation de ce coach à tous les athlètes
        List<Athlete> athletes = athleteRepo.findByCoachId(coachId);
        for (Athlete athlete : athletes) {
            athlete.setCoachId(null);
            athleteRepo.save(athlete);
            System.out.println("Removed coach from athlete: " + athlete.getId());
        }

        // 2. Supprimer toutes les séances de ce coach
        List<SeanceEntrainement> seances = seanceRepo.findByCoach_Id(coachId);
        if (!seances.isEmpty()) {
            seanceRepo.deleteAll(seances);
            System.out.println("Deleted " + seances.size() + " seances");
        }

        // 3. Supprimer le coach de la collection coaches
        coachRepo.deleteById(coachId);
        System.out.println("Deleted coach from coaches collection");

        System.out.println("=== COACH RELATED DATA DELETION COMPLETED ===");
    }

    /**
     * Supprimer toutes les données liées à un staff médical
     */
    private void deleteStaffRelatedData(String staffId) {
        System.out.println("=== DELETING STAFF RELATED DATA ===");
        System.out.println("Staff ID: " + staffId);

        // 1. Retirer l'assignation de ce staff à tous les coaches
        List<Coach> allCoaches = coachRepo.findAll();
        List<Coach> assignedCoaches = new ArrayList<>();
        for (Coach coach : allCoaches) {
            if (staffId.equals(coach.getStaffId())) {
                coach.setStaffId(null);
                coachRepo.save(coach);
                assignedCoaches.add(coach);
                System.out.println("Removed staff from coach: " + coach.getId());
            }
        }

        // 2. Supprimer tous les conseils créés par ce staff
        List<Conseil> conseils = conseilRepo.findByStaffMedical_Id(staffId);
        if (!conseils.isEmpty()) {
            conseilRepo.deleteAll(conseils);
            System.out.println("Deleted " + conseils.size() + " conseils created by staff");
        }

        // 3. Supprimer le staff de la collection staff_medical
        staffRepo.deleteById(staffId);
        System.out.println("Deleted staff from staff_medical collection");

        System.out.println("=== STAFF RELATED DATA DELETION COMPLETED ===");
    }

    public void fixUserPasswordDirectly(String email, String newPassword) {
        UserEntity user = getUserByEmail(email);
        String encoded = passwordEncoder.encode(newPassword);
        user.setMotDePass(encoded);
        userRepo.save(user);
        System.out.println("Password fixed for user: " + email);
        System.out.println("New hash: " + encoded);
    }
}