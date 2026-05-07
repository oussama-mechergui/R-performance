package com.example.SpringBoot.repositories;

import com.example.SpringBoot.entities.Rapport;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;

public interface RapportRepo extends MongoRepository<Rapport, String> {
    List<Rapport> findByAthlete_IdOrderByDateGenerationDesc(String athleteId);
    List<Rapport> findByDashboard_IdDashboardOrderByDateGenerationDesc(String dashboardId);
    List<Rapport> findByAthlete_Id(String athleteId);
}