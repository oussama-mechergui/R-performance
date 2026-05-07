package com.example.SpringBoot.serviceImplement;

import com.example.SpringBoot.entities.*;
import com.example.SpringBoot.payload.response.AthleteDTO;
import com.example.SpringBoot.repositories.*;
import com.example.SpringBoot.services.CoachInterface;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class CoachImplement implements CoachInterface {

    @Autowired
    private CoachRepo coachRepo;

    @Autowired
    private AthleteRepo athleteRepo;

    @Autowired
    private SeanceEntrainementRepo seanceRepo;

    @Autowired
    private RapportRepo rapportRepo;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserRepo userRepo;

    @Autowired
    private UserImplement userImplement;

    @Override
    public Coach addCoach(Coach coach) {
        return coachRepo.save(coach);
    }

    @Override
    public Coach updateCoach(String id, Coach coach) {
        System.out.println("========================================");
        System.out.println("=== UPDATE COACH CALLED ===");
        System.out.println("Coach ID: " + id);

        Coach existing = coachRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Coach not found with id: " + id));

        System.out.println("Existing coach specialty: '" + existing.getSpecialiteCoach() + "'");
        System.out.println("New coach specialty: '" + coach.getSpecialiteCoach() + "'");

        // Vérifier si la spécialité a changé
        boolean specialtyChanged = false;
        String oldSpecialty = existing.getSpecialiteCoach();
        String newSpecialty = coach.getSpecialiteCoach();

        if (newSpecialty != null && !newSpecialty.equals(oldSpecialty)) {
            specialtyChanged = true;
            System.out.println("!!! SPECIALTY CHANGED !!!");
            System.out.println("Old specialty: '" + oldSpecialty + "'");
            System.out.println("New specialty: '" + newSpecialty + "'");

            // Si la spécialité a changé, supprimer tous les assignations de ce coach aux athlètes
            removeCoachAssignments(id);
        } else {
            System.out.println("Specialty not changed or new specialty is null");
        }

        // Update specific fields
        if (coach.getSpecialiteCoach() != null) {
            existing.setSpecialiteCoach(coach.getSpecialiteCoach());
        }

        // IMPORTANT: Update staffId if provided
        if (coach.getStaffId() != null) {
            existing.setStaffId(coach.getStaffId());
        } else if (coach.getStaffId() == null) {
            existing.setStaffId(null);
        }

        Coach updatedCoach = coachRepo.save(existing);

        if (specialtyChanged) {
            System.out.println("✅ Coach specialty changed - removed all athlete assignments");
            userImplement.ensureNoEmailInRoleCollections();
        }

        System.out.println("=== UPDATE COACH COMPLETED ===");
        System.out.println("========================================");
        return updatedCoach;
    }

    /**
     * Supprimer toutes les assignations d'un coach aux athlètes
     * @param coachId L'ID du coach
     */
    private void removeCoachAssignments(String coachId) {
        try {
            System.out.println("=== REMOVING COACH ASSIGNMENTS ===");
            System.out.println("Looking for athletes with coachId: " + coachId);

            // Trouver tous les athlètes assignés à ce coach
            List<Athlete> assignedAthletes = athleteRepo.findByCoachId(coachId);

            System.out.println("Found " + assignedAthletes.size() + " athletes assigned to this coach");

            if (!assignedAthletes.isEmpty()) {
                for (Athlete athlete : assignedAthletes) {
                    System.out.println("  - Athlete ID: " + athlete.getId() + ", Name: " + athlete.getNomComplet());
                }

                // Pour chaque athlète, supprimer l'assignation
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

    @Override
    public void deleteCoach(String id) {
        System.out.println("=== DELETING COACH: " + id + " ===");
        removeCoachAssignments(id);
        coachRepo.deleteById(id);
        System.out.println("Coach deleted successfully");
    }

    @Override
    public Coach getCoachById(String id) {
        return coachRepo.findById(id).orElseThrow(() -> new RuntimeException("Coach not found"));
    }

    @Override
    public List<Coach> getAllCoachs() {
        return coachRepo.findAll();
    }

    public List<AthleteDTO> getAthletesByCoachId(String coachId) {
        try {
            System.out.println("=== getAthletesByCoachId START ===");
            System.out.println("Coach ID: " + coachId);

            Coach coach = coachRepo.findById(coachId)
                    .orElseThrow(() -> new RuntimeException("Coach not found: " + coachId));
            System.out.println("Coach found: " + coach.getNomComplet());

            List<Athlete> athletes = athleteRepo.findByCoachId(coachId);
            System.out.println("Found " + athletes.size() + " athletes from athleteRepo");

            List<AthleteDTO> enrichedAthletes = new ArrayList<>();
            for (Athlete athlete : athletes) {
                try {
                    UserEntity user = userRepo.findById(athlete.getId())
                            .orElse(null);

                    if (user != null) {
                        AthleteDTO dto = new AthleteDTO();
                        dto.setId(athlete.getId());
                        dto.setNomComplet(user.getNomComplet());
                        dto.setEmail(user.getEmail());
                        dto.setMotDePass(user.getMotDePass());
                        dto.setActive(user.isActive());
                        dto.setVerifie(user.isVerifie());
                        dto.setImageUrl(user.getImageUrl());
                        dto.setImagePublicId(user.getImagePublicId());
                        dto.setDocumentUrl(user.getDocumentUrl());
                        dto.setDocumentPublicId(user.getDocumentPublicId());
                        dto.setDocumentVerified(user.isDocumentVerified());
                        dto.setDocumentName(user.getDocumentName());
                        dto.setDocumentUploadDate(user.getDocumentUploadDate());
                        dto.setRole(user.getRole());
                        dto.setSpecialiteAthlete(athlete.getSpecialiteAthlete());
                        dto.setCodeAthlete(athlete.getCodeAthlete());
                        dto.setCoachId(athlete.getCoachId());

                        enrichedAthletes.add(dto);
                    }
                } catch (Exception e) {
                    System.err.println("Error enriching athlete " + athlete.getId() + ": " + e.getMessage());
                }
            }

            return enrichedAthletes;
        } catch (Exception e) {
            System.err.println("ERROR in getAthletesByCoachId: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Error getting athletes: " + e.getMessage(), e);
        }
    }

    // ======================= SEANCES MANAGEMENT =======================

    @Override
    public List<SeanceEntrainement> consulterSeances(String id) {
        return seanceRepo.findByCoach_Id(id);
    }

    @Override
    @PreAuthorize("hasRole('COACH')")
    public List<SeanceEntrainement> getAllSeances(String coachId) {
        List<SeanceEntrainement> seances = seanceRepo.findByCoach_IdOrderByDateDesc(coachId);
        return enrichSeancesWithUserData(seances);
    }

    @Override
    @PreAuthorize("hasRole('COACH')")
    public SeanceEntrainement ajouterSeance(SeanceEntrainement seance, String coachId) {
        Coach coach = coachRepo.findById(coachId)
                .orElseThrow(() -> new RuntimeException("Coach not found"));

        if (seance.getCompleted() == null) {
            seance.setCompleted(false);
        }

        seance.setCoach(coach);

        if (seance.getAthletes() == null) {
            seance.setAthletes(new ArrayList<>());
        }

        return seanceRepo.save(seance);
    }

    @Override
    @PreAuthorize("hasRole('COACH')")
    public SeanceEntrainement updateSeance(String seanceId, SeanceEntrainement seance, String coachId) {
        SeanceEntrainement existingSeance = seanceRepo.findById(seanceId)
                .orElseThrow(() -> new RuntimeException("Seance not found"));

        if (!existingSeance.getCoach().getId().equals(coachId)) {
            throw new RuntimeException("You don't have permission to update this seance");
        }

        existingSeance.setTitre(seance.getTitre());
        existingSeance.setDate(seance.getDate());
        existingSeance.setHeure(seance.getHeure());
        existingSeance.setDuree(seance.getDuree());
        existingSeance.setIntensite(seance.getIntensite());
        existingSeance.setTypeSeance(seance.getTypeSeance());
        existingSeance.setExercices(seance.getExercices());
        existingSeance.setNotes(seance.getNotes());
        existingSeance.setCompleted(seance.getCompleted());
        existingSeance.setAthletes(seance.getAthletes());

        return seanceRepo.save(existingSeance);
    }

    @Override
    @PreAuthorize("hasRole('COACH')")
    public void deleteSeance(String seanceId, String coachId) {
        SeanceEntrainement seance = seanceRepo.findById(seanceId)
                .orElseThrow(() -> new RuntimeException("Seance not found"));

        if (!seance.getCoach().getId().equals(coachId)) {
            throw new RuntimeException("You don't have permission to delete this seance");
        }

        seanceRepo.deleteById(seanceId);
    }

    @Override
    @PreAuthorize("hasRole('COACH')")
    public SeanceEntrainement getSeanceById(String seanceId) {
        SeanceEntrainement seance = seanceRepo.findById(seanceId)
                .orElseThrow(() -> new RuntimeException("Seance not found"));
        return enrichSeanceWithUserData(seance);
    }

    @Override
    @PreAuthorize("hasRole('COACH')")
    public SeanceEntrainement toggleSeanceComplete(String seanceId) {
        SeanceEntrainement seance = seanceRepo.findById(seanceId)
                .orElseThrow(() -> new RuntimeException("Seance not found"));

        seance.setCompleted(!seance.getCompleted());
        return seanceRepo.save(seance);
    }

    @Override
    @PreAuthorize("hasRole('COACH')")
    public List<Athlete> getAvailableAthletes() {
        return athleteRepo.findAll();
    }

    public List<SeanceEntrainement> getSeancesByAthleteId(String athleteId) {
        List<SeanceEntrainement> seances = seanceRepo.findByAthletes_Id(athleteId);
        return enrichSeancesWithUserData(seances);
    }

    // Add the same enrichment helper methods as in AthleteImplement
    private SeanceEntrainement enrichSeanceWithUserData(SeanceEntrainement seance) {
        if (seance == null) return seance;

        // Enrich athletes in the seance
        if (seance.getAthletes() != null && !seance.getAthletes().isEmpty()) {
            List<Athlete> enrichedAthletes = new ArrayList<>();
            for (Athlete athlete : seance.getAthletes()) {
                try {
                    // Fetch user data from users collection
                    UserEntity user = userRepo.findById(athlete.getId()).orElse(null);

                    if (user != null) {
                        // Create enriched athlete with data from both collections
                        Athlete enrichedAthlete = new Athlete();
                        // Copy role-specific fields
                        enrichedAthlete.setId(athlete.getId());
                        enrichedAthlete.setSpecialiteAthlete(athlete.getSpecialiteAthlete());
                        enrichedAthlete.setCodeAthlete(athlete.getCodeAthlete());
                        enrichedAthlete.setCoachId(athlete.getCoachId());
                        // Add common fields from users collection
                        enrichedAthlete.setNomComplet(user.getNomComplet());
                        enrichedAthlete.setEmail(user.getEmail());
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
                        enrichedAthletes.add(enrichedAthlete);
                    } else {
                        enrichedAthletes.add(athlete);
                    }
                } catch (Exception e) {
                    System.err.println("Error enriching athlete " + athlete.getId() + ": " + e.getMessage());
                    enrichedAthletes.add(athlete);
                }
            }
            seance.setAthletes(enrichedAthletes);
        }

        // Enrich coach data
        if (seance.getCoach() != null) {
            try {
                UserEntity coachUser = userRepo.findById(seance.getCoach().getId()).orElse(null);
                if (coachUser != null) {
                    Coach enrichedCoach = new Coach();
                    enrichedCoach.setId(seance.getCoach().getId());
                    enrichedCoach.setSpecialiteCoach(seance.getCoach().getSpecialiteCoach());
                    enrichedCoach.setStaffId(seance.getCoach().getStaffId());
                    enrichedCoach.setNomComplet(coachUser.getNomComplet());
                    enrichedCoach.setEmail(coachUser.getEmail());
                    enrichedCoach.setActive(coachUser.isActive());
                    enrichedCoach.setVerifie(coachUser.isVerifie());
                    enrichedCoach.setRole(coachUser.getRole());
                    enrichedCoach.setImageUrl(coachUser.getImageUrl());
                    enrichedCoach.setImagePublicId(coachUser.getImagePublicId());
                    seance.setCoach(enrichedCoach);
                }
            } catch (Exception e) {
                System.err.println("Error enriching coach: " + e.getMessage());
            }
        }

        return seance;
    }


    private List<SeanceEntrainement> enrichSeancesWithUserData(List<SeanceEntrainement> seances) {
        if (seances == null) return seances;
        for (int i = 0; i < seances.size(); i++) {
            seances.set(i, enrichSeanceWithUserData(seances.get(i)));
        }
        return seances;
    }

    // ======================= Rapports =======================
    @Override
    public Rapport ajouterRapport(Rapport rapport) {
        return rapportRepo.save(rapport);
    }

    @Override
    public Rapport getRapportById(String idRapport) {
        return rapportRepo.findById(idRapport).orElseThrow(() -> new RuntimeException("Rapport not found"));
    }

    public List<Coach> findCoachesBySpecialty(String specialty) {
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
}