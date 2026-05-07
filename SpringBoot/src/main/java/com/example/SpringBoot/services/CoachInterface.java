// CoachInterface.java
package com.example.SpringBoot.services;

import com.example.SpringBoot.entities.Athlete;
import com.example.SpringBoot.entities.Coach;
import com.example.SpringBoot.entities.SeanceEntrainement;
import com.example.SpringBoot.entities.Rapport;
import com.example.SpringBoot.payload.response.AthleteDTO;  // Ajouter cet import

import java.util.List;

public interface CoachInterface {

    Coach addCoach(Coach coach);
    Coach updateCoach(String id, Coach coach);
    void deleteCoach(String id);
    Coach getCoachById(String id);
    List<Coach> getAllCoachs();

    // Get athletes by coach ID - MODIFIER LE TYPE DE RETOUR
    List<AthleteDTO> getAthletesByCoachId(String coachId);

    // Gestion des séances
    List<SeanceEntrainement> consulterSeances(String id);
    List<SeanceEntrainement> getAllSeances(String coachId);
    SeanceEntrainement ajouterSeance(SeanceEntrainement seance, String coachId);
    SeanceEntrainement updateSeance(String seanceId, SeanceEntrainement seance, String coachId);
    void deleteSeance(String seanceId, String coachId);
    SeanceEntrainement getSeanceById(String seanceId);
    SeanceEntrainement toggleSeanceComplete(String seanceId);
    List<Athlete> getAvailableAthletes();

    // Get seances by athlete ID
    List<SeanceEntrainement> getSeancesByAthleteId(String athleteId);

    // Gestion des rapports
    Rapport ajouterRapport(Rapport rapport);
    Rapport getRapportById(String idRapport);

    // Find coaches by specialty
    List<Coach> findCoachesBySpecialty(String specialty);
}