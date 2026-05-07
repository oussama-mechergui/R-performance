package com.example.SpringBoot.repositories;

import com.example.SpringBoot.entities.Dashboard;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.Optional;

public interface DashboardRepo extends MongoRepository<Dashboard, String> {
    Optional<Dashboard> findByAthlete_Id(String athleteId);
    Optional<Dashboard> findByLicence(String licence);
    List<Dashboard> findByCatégorie(String categorie);
    List<Dashboard> findBySaison(String saison);
    List<Dashboard> findByAgeBetween(int ageMin, int ageMax);
}