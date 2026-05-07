package com.example.SpringBoot.services;

import com.example.SpringBoot.entities.Performance;

import java.util.Date;
import java.util.List;

public interface PerformanceInterface {
    // CRUD de base
    Performance addPerformance(Performance performance);
    Performance updatePerformance(String id, Performance performance);
    void deletePerformance(String id);
    Performance getPerformanceById(String id);
    List<Performance> getAllPerformances();

    // Méthodes de recherche
    List<Performance> getPerformancesByDashboardId(String dashboardId);
    List<Performance> getPerformancesByDateRange(Date startDate, Date endDate);
    List<Performance> getPerformancesByMinVitesse(double vitesse);
    List<Performance> getPerformancesByMinEndurance(double endurance);
    List<Performance> getPerformancesByMinForce(double force);
    List<Performance> getPerformancesByIndicateurSpecifique(String indicateur, double valeur);
}