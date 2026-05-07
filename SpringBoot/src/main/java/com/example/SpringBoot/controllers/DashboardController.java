package com.example.SpringBoot.controllers;

import com.example.SpringBoot.entities.Athlete;
import com.example.SpringBoot.entities.Dashboard;
import com.example.SpringBoot.entities.UserEntity;
import com.example.SpringBoot.repositories.AthleteRepo;
import com.example.SpringBoot.repositories.UserRepo;
import com.example.SpringBoot.serviceImplement.DashboardImplement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/dashboards")
public class DashboardController {

    @Autowired
    private DashboardImplement dashboardImplement;

    @Autowired
    private UserRepo userRepo;

    @Autowired
    private AthleteRepo athleteRepo;

    @PostMapping("/addDashboard")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Dashboard> addDashboard(@RequestBody Dashboard dashboard) {
        try {
            Dashboard newDashboard = dashboardImplement.addDashboard(dashboard);
            return new ResponseEntity<>(newDashboard, HttpStatus.CREATED);
        } catch (Exception e) {
            e.printStackTrace();
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @PutMapping("/updateDashboard/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Dashboard> updateDashboard(@PathVariable String id, @RequestBody Dashboard dashboard) {
        try {
            Dashboard updatedDashboard = dashboardImplement.updateDashboard(id, dashboard);
            return new ResponseEntity<>(updatedDashboard, HttpStatus.OK);
        } catch (RuntimeException e) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
    }

    @DeleteMapping("/deleteDashboard/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<HttpStatus> deleteDashboard(@PathVariable String id) {
        try {
            dashboardImplement.deleteDashboard(id);
            return new ResponseEntity<>(HttpStatus.NO_CONTENT);
        } catch (RuntimeException e) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
    }

    @GetMapping("/getDashboardById/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Dashboard> getDashboardById(@PathVariable String id) {
        try {
            Dashboard dashboard = dashboardImplement.getDashboardById(id);
            return new ResponseEntity<>(dashboard, HttpStatus.OK);
        } catch (RuntimeException e) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
    }

    @GetMapping("/getAllDashboards")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Dashboard>> getAllDashboards() {
        return new ResponseEntity<>(dashboardImplement.getAllDashboards(), HttpStatus.OK);
    }

    // Dans DashboardController.java, modifiez la méthode getDashboardByAthleteId
    @GetMapping("/athlete/{athleteId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Dashboard> getDashboardByAthleteId(@PathVariable String athleteId) {
        try {
            System.out.println("=== GET DASHBOARD BY ATHLETE ID ===");
            System.out.println("Athlete ID: " + athleteId);

            Dashboard dashboard = dashboardImplement.getDashboardByAthleteId(athleteId);

            // Enrichir avec le nom de l'utilisateur si nécessaire
            if (dashboard != null && (dashboard.getNomAthlete() == null || dashboard.getNomAthlete().isEmpty())) {
                UserEntity user = userRepo.findById(athleteId).orElse(null);
                if (user != null) {
                    dashboard.setNomAthlete(user.getNomComplet());
                    dashboardImplement.updateDashboard(dashboard.getIdDashboard(), dashboard);
                }
            }

            System.out.println("Dashboard found: " + (dashboard != null));
            if (dashboard != null) {
                System.out.println("Dashboard ID: " + dashboard.getIdDashboard());
                System.out.println("Dashboard licence: " + dashboard.getLicence());
                System.out.println("Dashboard nomAthlete: " + dashboard.getNomAthlete());
                System.out.println("Dashboard age: " + dashboard.getAge());
                System.out.println("Dashboard poste: " + dashboard.getPoste());
                System.out.println("Dashboard saison: " + dashboard.getSaison());
            }

            return new ResponseEntity<>(dashboard, HttpStatus.OK);
        } catch (RuntimeException e) {
            System.err.println("Dashboard error: " + e.getMessage());
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
    }

    @GetMapping("/licence/{licence}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Dashboard> getDashboardByLicence(@PathVariable String licence) {
        try {
            Dashboard dashboard = dashboardImplement.getDashboardByLicence(licence);
            return new ResponseEntity<>(dashboard, HttpStatus.OK);
        } catch (RuntimeException e) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
    }

    @GetMapping("/categorie/{categorie}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<Dashboard>> getDashboardsByCategorie(@PathVariable String categorie) {
        return new ResponseEntity<>(dashboardImplement.getDashboardsByCategorie(categorie), HttpStatus.OK);
    }

    @GetMapping("/saison/{saison}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<Dashboard>> getDashboardsBySaison(@PathVariable String saison) {
        return new ResponseEntity<>(dashboardImplement.getDashboardsBySaison(saison), HttpStatus.OK);
    }

    @GetMapping("/age-range")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<Dashboard>> getDashboardsByAgeRange(
            @RequestParam int ageMin,
            @RequestParam int ageMax) {
        return new ResponseEntity<>(dashboardImplement.getDashboardsByAgeRange(ageMin, ageMax), HttpStatus.OK);
    }

    @GetMapping("/athlete/{athleteId}/enriched")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> getEnrichedDashboardByAthleteId(@PathVariable String athleteId) {
        try {
            Dashboard dashboard = dashboardImplement.getDashboardByAthleteId(athleteId);

            // Récupérer l'athlète depuis UserEntity pour les infos complètes
            UserEntity user = userRepo.findById(athleteId).orElse(null);
            Athlete athlete = athleteRepo.findById(athleteId).orElse(null);

            Map<String, Object> enrichedResponse = new HashMap<>();
            enrichedResponse.put("dashboard", dashboard);

            if (user != null) {
                enrichedResponse.put("nomComplet", user.getNomComplet());
                enrichedResponse.put("email", user.getEmail());
            }

            if (athlete != null) {
                enrichedResponse.put("specialiteAthlete", athlete.getSpecialiteAthlete());
                enrichedResponse.put("codeAthlete", athlete.getCodeAthlete());
                enrichedResponse.put("coachId", athlete.getCoachId());
            }

            return ResponseEntity.ok(enrichedResponse);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }
}