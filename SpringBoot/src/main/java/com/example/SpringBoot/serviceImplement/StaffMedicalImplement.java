package com.example.SpringBoot.serviceImplement;

import com.example.SpringBoot.entities.*;
import com.example.SpringBoot.repositories.*;
import com.example.SpringBoot.services.StaffMedicalInterface;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.List;

@Service
public class StaffMedicalImplement implements StaffMedicalInterface {

    @Autowired
    private StaffMedicalRepo staffRepo;

    @Autowired
    private ConseilRepo conseilRepo;

    @Autowired
    private AthleteRepo athleteRepo;

    @Autowired
    private CoachRepo coachRepo;

    @Autowired
    private UserRepo userRepo;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserImplement userImplement;

    @Override
    public StaffMedical addStaff(StaffMedical staff) {
        return staffRepo.save(staff);
    }

    @Override
    public StaffMedical updateStaff(String id, StaffMedical staff) {
        System.out.println("========================================");
        System.out.println("=== UPDATE STAFF CALLED ===");
        System.out.println("Staff ID: " + id);

        StaffMedical existing = staffRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Staff not found with id: " + id));

        System.out.println("Existing staff specialty: '" + existing.getSpecialiteStaff() + "'");
        System.out.println("New staff specialty: '" + staff.getSpecialiteStaff() + "'");

        // Vérifier si la spécialité a changé
        boolean specialtyChanged = false;
        String oldSpecialty = existing.getSpecialiteStaff();
        String newSpecialty = staff.getSpecialiteStaff();

        if (newSpecialty != null && !newSpecialty.equals(oldSpecialty)) {
            specialtyChanged = true;
            System.out.println("!!! STAFF SPECIALTY CHANGED !!!");
            System.out.println("Old specialty: '" + oldSpecialty + "'");
            System.out.println("New specialty: '" + newSpecialty + "'");

            // Si la spécialité a changé, supprimer toutes les assignations de ce staff aux coaches
            removeStaffAssignments(id);
        } else {
            System.out.println("Staff specialty not changed or new specialty is null");
        }

        // Only update specific fields
        if (staff.getSpecialiteStaff() != null) {
            existing.setSpecialiteStaff(staff.getSpecialiteStaff());
        }

        StaffMedical updatedStaff = staffRepo.save(existing);

        if (specialtyChanged) {
            System.out.println("✅ Staff specialty changed - removed all coach assignments");
            userImplement.ensureNoEmailInRoleCollections();
        }

        System.out.println("=== UPDATE STAFF COMPLETED ===");
        System.out.println("========================================");
        return updatedStaff;
    }

    /**
     * Supprimer toutes les assignations d'un staff aux coaches
     * @param staffId L'ID du staff
     */
    private void removeStaffAssignments(String staffId) {
        try {
            System.out.println("=== REMOVING STAFF ASSIGNMENTS ===");
            System.out.println("Looking for coaches with staffId: " + staffId);

            // Trouver tous les coaches assignés à ce staff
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

                // Pour chaque coach, supprimer l'assignation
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

    @Override
    public void deleteStaff(String id) {
        System.out.println("=== DELETING STAFF: " + id + " ===");
        removeStaffAssignments(id);
        staffRepo.deleteById(id);
        System.out.println("Staff deleted successfully");
    }

    @Override
    public StaffMedical getStaffById(String id) {
        return staffRepo.findById(id).orElseThrow();
    }

    @Override
    public List<StaffMedical> getAllStaff() {
        return staffRepo.findAll();
    }

    // ======================= Conseils =======================
    @Override
    public Conseil addConseil(Conseil conseil, String staffId, String id) {
        StaffMedical staff = staffRepo.findById(staffId).orElseThrow();
        Athlete athlete = athleteRepo.findById(id).orElseThrow();

        conseil.setStaffMedical(staff);
        conseil.setAthlete(athlete);

        return conseilRepo.save(conseil);
    }

    @Override
    public List<Conseil> getConseilsByAthleteId(String id) {
        return conseilRepo.findByAthlete_Id(id);
    }

    @Override
    public List<Conseil> getConseilsByStaffId(String id) {
        return conseilRepo.findByStaffMedical_Id(id);
    }

    // ======================= COACH ASSIGNMENT FOR STAFF =======================

    public List<Coach> getAvailableCoachesForAthlete(String athleteId) {
        Athlete athlete = athleteRepo.findById(athleteId)
                .orElseThrow(() -> new RuntimeException("Athlete not found with id: " + athleteId));

        String specialty = athlete.getSpecialiteAthlete();

        if (specialty == null || specialty.isEmpty()) {
            return List.of();
        }

        List<Coach> coaches = coachRepo.findBySpecialiteCoachIgnoreCase(specialty);

        List<Coach> enrichedCoaches = new ArrayList<>();
        for (Coach coach : coaches) {
            try {
                UserEntity user = userRepo.findById(coach.getId())
                        .orElseThrow(() -> new RuntimeException("User not found"));

                Coach enrichedCoach = new Coach();
                enrichedCoach.setId(coach.getId());
                enrichedCoach.setNomComplet(user.getNomComplet());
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

                enrichedCoaches.add(enrichedCoach);
            } catch (Exception e) {
                System.err.println("Error enriching coach " + coach.getId() + ": " + e.getMessage());
                enrichedCoaches.add(coach);
            }
        }

        return enrichedCoaches;
    }

    public Athlete assignCoachToAthlete(String athleteId, String coachId) {
        Athlete athlete = athleteRepo.findById(athleteId)
                .orElseThrow(() -> new RuntimeException("Athlete not found with id: " + athleteId));

        Coach coach = coachRepo.findById(coachId)
                .orElseThrow(() -> new RuntimeException("Coach not found with id: " + coachId));

        if (!coach.getSpecialiteCoach().equalsIgnoreCase(athlete.getSpecialiteAthlete())) {
            throw new RuntimeException("Coach specialty does not match athlete specialty");
        }

        athlete.setCoachId(coachId);
        return athleteRepo.save(athlete);
    }

    public Athlete removeCoachFromAthlete(String athleteId) {
        Athlete athlete = athleteRepo.findById(athleteId)
                .orElseThrow(() -> new RuntimeException("Athlete not found with id: " + athleteId));

        athlete.setCoachId(null);
        return athleteRepo.save(athlete);
    }

    public Coach getAssignedCoachForAthlete(String athleteId) {
        Athlete athlete = athleteRepo.findById(athleteId)
                .orElseThrow(() -> new RuntimeException("Athlete not found with id: " + athleteId));

        if (athlete.getCoachId() == null) {
            return null;
        }

        Coach coach = coachRepo.findById(athlete.getCoachId())
                .orElseThrow(() -> new RuntimeException("Assigned coach not found"));

        try {
            UserEntity user = userRepo.findById(coach.getId())
                    .orElseThrow(() -> new RuntimeException("User not found"));

            Coach enrichedCoach = new Coach();
            enrichedCoach.setId(coach.getId());
            enrichedCoach.setNomComplet(user.getNomComplet());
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

            return enrichedCoach;
        } catch (Exception e) {
            return coach;
        }
    }
}