package com.example.SpringBoot.serviceImplement;

import com.example.SpringBoot.entities.Dashboard;
import com.example.SpringBoot.entities.Athlete;
import com.example.SpringBoot.repositories.DashboardRepo;
import com.example.SpringBoot.repositories.AthleteRepo;
import com.example.SpringBoot.services.DashboardInterface;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DashboardImplement implements DashboardInterface {

    @Autowired
    private DashboardRepo dashboardRepo;

    @Autowired
    private AthleteRepo athleteRepo;

    @Override
    public Dashboard addDashboard(Dashboard dashboard) {
        if (dashboard.getAthlete() != null && dashboard.getAthlete().getId() != null) {
            Athlete athlete = athleteRepo.findById(dashboard.getAthlete().getId())
                    .orElseThrow(() -> new RuntimeException("Athlete not found"));
            dashboard.setAthlete(athlete);
        }
        return dashboardRepo.save(dashboard);
    }

    @Override
    public Dashboard updateDashboard(String id, Dashboard dashboard) {
        Dashboard d = dashboardRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Dashboard not found"));

        if (dashboard.getLicence() != null) d.setLicence(dashboard.getLicence());
        if (dashboard.getNomAthlete() != null) d.setNomAthlete(dashboard.getNomAthlete());
        if (dashboard.getDateNaissance() != null) d.setDateNaissance(dashboard.getDateNaissance());
        if (dashboard.getAge() > 0) d.setAge(dashboard.getAge());
        if (dashboard.getCatégorie() != null) d.setCatégorie(dashboard.getCatégorie());
        if (dashboard.getPoste() != null) d.setPoste(dashboard.getPoste());
        if (dashboard.getSaison() != null) d.setSaison(dashboard.getSaison());

        if (dashboard.getAthlete() != null && dashboard.getAthlete().getId() != null) {
            Athlete athlete = athleteRepo.findById(dashboard.getAthlete().getId())
                    .orElseThrow(() -> new RuntimeException("Athlete not found"));
            d.setAthlete(athlete);
        }

        return dashboardRepo.save(d);
    }

    @Override
    public void deleteDashboard(String id) {
        dashboardRepo.deleteById(id);
    }

    @Override
    public Dashboard getDashboardById(String id) {
        return dashboardRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Dashboard not found"));
    }

    @Override
    public List<Dashboard> getAllDashboards() {
        return dashboardRepo.findAll();
    }

    @Override
    public Dashboard getDashboardByAthleteId(String athleteId) {
        Dashboard dashboard = dashboardRepo.findByAthlete_Id(athleteId)
                .orElseThrow(() -> new RuntimeException("Dashboard not found"));

        // Enrichir avec le nom de l'athlète
        try {
            Athlete athlete = athleteRepo.findById(athleteId).orElse(null);
            if (athlete != null && (dashboard.getNomAthlete() == null || dashboard.getNomAthlete().isEmpty())) {
                dashboard.setNomAthlete(athlete.getNomComplet());
                dashboardRepo.save(dashboard);
                System.out.println("Updated dashboard nomAthlete to: " + athlete.getNomComplet());
            }
        } catch (Exception e) {
            System.err.println("Error enriching dashboard: " + e.getMessage());
        }

        return dashboard;
    }

    @Override
    public Dashboard getDashboardByLicence(String licence) {
        return dashboardRepo.findByLicence(licence)
                .orElseThrow(() -> new RuntimeException("Dashboard not found"));
    }

    @Override
    public List<Dashboard> getDashboardsByCategorie(String categorie) {
        return dashboardRepo.findByCatégorie(categorie);
    }

    @Override
    public List<Dashboard> getDashboardsBySaison(String saison) {
        return dashboardRepo.findBySaison(saison);
    }

    @Override
    public List<Dashboard> getDashboardsByAgeRange(int ageMin, int ageMax) {
        return dashboardRepo.findByAgeBetween(ageMin, ageMax);
    }
}