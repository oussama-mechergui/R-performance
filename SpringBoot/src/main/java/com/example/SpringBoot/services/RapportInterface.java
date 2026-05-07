package com.example.SpringBoot.services;

import com.example.SpringBoot.entities.Rapport;

import java.util.Date;
import java.util.List;

public interface RapportInterface {
    Rapport genererRapport(String athleteId, String typeRapport, Date dateDebut, Date dateFin);
    Rapport getRapportById(String id);
    List<Rapport> getRapportsByAthleteId(String athleteId);
    byte[] exporterRapportPDF(String rapportId);
    byte[] exporterRapportWord(String rapportId);
    void deleteRapport(String id);
}