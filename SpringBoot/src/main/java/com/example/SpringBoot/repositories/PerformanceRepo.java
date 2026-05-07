package com.example.SpringBoot.repositories;

import com.example.SpringBoot.entities.Performance;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.util.Date;
import java.util.List;

public interface PerformanceRepo extends MongoRepository<Performance, String> {

    List<Performance> findByDashboard_IdDashboard(String dashboardId);

    List<Performance> findByDateBetween(Date startDate, Date endDate);

    List<Performance> findByVitesseGreaterThan(double vitesse);

    List<Performance> findByEnduranceGreaterThan(double endurance);

    List<Performance> findByForceGreaterThan(double force);

    @Query("{ 'indicateursSpecifiques.?0': { $gt: ?1 } }")
    List<Performance> findByIndicateurSpecifiqueGreaterThan(String indicateur, double valeur);
}