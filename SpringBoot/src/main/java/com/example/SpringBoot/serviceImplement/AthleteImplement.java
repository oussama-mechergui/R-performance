package com.example.SpringBoot.serviceImplement;

import com.example.SpringBoot.entities.*;
import com.example.SpringBoot.repositories.*;
import com.example.SpringBoot.services.AthleteInterface;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class AthleteImplement implements AthleteInterface {

    @Autowired
    private AthleteRepo athleteRepo;

    @Autowired
    private SeanceEntrainementRepo seanceRepo;

    @Autowired
    private ConseilRepo conseilRepo;

    @Autowired
    private CoachRepo coachRepo;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserRepo userRepo;

    @Override
    public Athlete addAthlete(Athlete athlete) {
        // Only set specific fields - no password encoding here
        int code;
        do {
            code = (int)(Math.random() * 1000000);
        } while(athleteRepo.existsByCodeAthlete(code));
        athlete.setCodeAthlete(code);
        return athleteRepo.save(athlete);
    }

    @Override
    public Athlete updateAthlete(String id, Athlete athlete) {
        Athlete a = athleteRepo.findById(id).orElseThrow();

        // Only update specific fields
        a.setSpecialiteAthlete(athlete.getSpecialiteAthlete());
        a.setCodeAthlete(athlete.getCodeAthlete());

        return athleteRepo.save(a);
    }

    @Override
    public void deleteAthlete(String id) {
        athleteRepo.deleteById(id);
    }

    @Override
    public Athlete getAthleteById(String id) {
        return athleteRepo.findById(id).orElseThrow();
    }

    @Override
    public List<Athlete> getAllAthletes() {
        return athleteRepo.findAll();
    }

    @Override
    public List<SeanceEntrainement> consulterSeances(String id) {
        List<SeanceEntrainement> seances = seanceRepo.findByAthletes_Id(id);
        // Enrich each seance with user data
        return enrichSeancesWithUserData(seances);
    }


    // Helper method to enrich a single seance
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

    // Helper method to enrich multiple seances
    private List<SeanceEntrainement> enrichSeancesWithUserData(List<SeanceEntrainement> seances) {
        if (seances == null) return seances;
        for (int i = 0; i < seances.size(); i++) {
            seances.set(i, enrichSeanceWithUserData(seances.get(i)));
        }
        return seances;
    }

    @Override
    public List<Conseil> consulterConseils(String id) {
        return conseilRepo.findByAthlete_Id(id);
    }

    // ========== COACH ASSIGNMENT METHODS ==========

    public Athlete assignCoach(String athleteId, String coachId) {
        Athlete athlete = athleteRepo.findById(athleteId)
                .orElseThrow(() -> new RuntimeException("Athlete not found with id: " + athleteId));

        Coach coach = coachRepo.findById(coachId)
                .orElseThrow(() -> new RuntimeException("Coach not found with id: " + coachId));

        // Verify specialty match
        if (!coach.getSpecialiteCoach().equalsIgnoreCase(athlete.getSpecialiteAthlete())) {
            throw new RuntimeException("Coach specialty does not match athlete specialty");
        }

        athlete.setCoachId(coachId);
        return athleteRepo.save(athlete);
    }

    public Athlete removeCoach(String athleteId) {
        Athlete athlete = athleteRepo.findById(athleteId)
                .orElseThrow(() -> new RuntimeException("Athlete not found with id: " + athleteId));

        athlete.setCoachId(null);
        return athleteRepo.save(athlete);
    }

    public Coach getAssignedCoach(String athleteId) {
        Athlete athlete = athleteRepo.findById(athleteId)
                .orElseThrow(() -> new RuntimeException("Athlete not found with id: " + athleteId));

        if (athlete.getCoachId() == null) {
            return null;
        }

        return coachRepo.findById(athlete.getCoachId())
                .orElseThrow(() -> new RuntimeException("Assigned coach not found"));
    }

    // Note: Image and document methods removed from AthleteImplement
}