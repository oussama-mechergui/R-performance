package com.example.SpringBoot.services;

import com.example.SpringBoot.entities.Athlete;
import com.example.SpringBoot.entities.Conseil;
import com.example.SpringBoot.entities.SeanceEntrainement;

import java.util.List;

public interface AthleteInterface {

    Athlete addAthlete(Athlete athlete);
    Athlete updateAthlete(String id, Athlete athlete);
    void deleteAthlete(String id);
    Athlete getAthleteById(String id);
    List<Athlete> getAllAthletes();

    List<SeanceEntrainement> consulterSeances(String id);
    List<Conseil> consulterConseils(String id);
}