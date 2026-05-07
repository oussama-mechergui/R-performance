package com.example.SpringBoot.services;

import com.example.SpringBoot.entities.Dashboard;
import java.util.List;

public interface DashboardInterface {
    Dashboard addDashboard(Dashboard dashboard);
    Dashboard updateDashboard(String id, Dashboard dashboard);
    void deleteDashboard(String id);
    Dashboard getDashboardById(String id);
    List<Dashboard> getAllDashboards();
    Dashboard getDashboardByAthleteId(String athleteId);
    Dashboard getDashboardByLicence(String licence);
    List<Dashboard> getDashboardsByCategorie(String categorie);
    List<Dashboard> getDashboardsBySaison(String saison);
    List<Dashboard> getDashboardsByAgeRange(int ageMin, int ageMax);
}