package com.example.SpringBoot.controllers;

import com.example.SpringBoot.entities.Performance;
import com.example.SpringBoot.serviceImplement.PerformanceImplement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.List;

@RestController
@RequestMapping("/performances")
public class PerformanceController {

    @Autowired
    private PerformanceImplement performanceImplement;

    @PostMapping("/addPerformance")
    public ResponseEntity<Performance> addPerformance(@RequestBody Performance performance) {
        try {
            Performance newPerformance = performanceImplement.addPerformance(performance);
            return new ResponseEntity<>(newPerformance, HttpStatus.CREATED);
        } catch (Exception e) {
            e.printStackTrace();
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @PutMapping("/updatePerformance/{id}")
    public ResponseEntity<Performance> updatePerformance(@PathVariable String id, @RequestBody Performance performance) {
        try {
            Performance updatedPerformance = performanceImplement.updatePerformance(id, performance);
            return new ResponseEntity<>(updatedPerformance, HttpStatus.OK);
        } catch (RuntimeException e) {
            if (e.getMessage().contains("not found")) {
                return new ResponseEntity<>(HttpStatus.NOT_FOUND);
            }
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @DeleteMapping("/deletePerformance/{id}")
    public ResponseEntity<HttpStatus> deletePerformance(@PathVariable String id) {
        try {
            performanceImplement.deletePerformance(id);
            return new ResponseEntity<>(HttpStatus.NO_CONTENT);
        } catch (RuntimeException e) {
            if (e.getMessage().contains("not found")) {
                return new ResponseEntity<>(HttpStatus.NOT_FOUND);
            }
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping("/getPerformanceById/{id}")
    public ResponseEntity<Performance> getPerformanceById(@PathVariable String id) {
        try {
            Performance performance = performanceImplement.getPerformanceById(id);
            return new ResponseEntity<>(performance, HttpStatus.OK);
        } catch (RuntimeException e) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
    }

    @GetMapping("/getAllPerformances")
    public ResponseEntity<List<Performance>> getAllPerformances() {
        try {
            List<Performance> performances = performanceImplement.getAllPerformances();
            return new ResponseEntity<>(performances, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping("/dashboard/{dashboardId}")
    public ResponseEntity<List<Performance>> getPerformancesByDashboardId(@PathVariable String dashboardId) {
        try {
            System.out.println("=== GET PERFORMANCES BY DASHBOARD ID ===");
            System.out.println("Dashboard ID: " + dashboardId);

            List<Performance> performances = performanceImplement.getPerformancesByDashboardId(dashboardId);

            System.out.println("Performances found: " + performances.size());
            if (!performances.isEmpty()) {
                System.out.println("First performance - vitesse: " + performances.get(0).getVitesse());
                System.out.println("First performance - endurance: " + performances.get(0).getEndurance());
                System.out.println("First performance - force: " + performances.get(0).getForce());
                if (performances.get(0).getIndicateursSpecifiques() != null) {
                    System.out.println("First performance - vma: " + performances.get(0).getIndicateursSpecifiques().get("vma"));
                    System.out.println("First performance - vo2max: " + performances.get(0).getIndicateursSpecifiques().get("vo2max"));
                }
            }

            return new ResponseEntity<>(performances, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Performances error: " + e.getMessage());
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping("/date-range")
    public ResponseEntity<List<Performance>> getPerformancesByDateRange(
            @RequestParam Date startDate,
            @RequestParam Date endDate) {
        try {
            List<Performance> performances = performanceImplement.getPerformancesByDateRange(startDate, endDate);
            return new ResponseEntity<>(performances, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping("/min-vitesse/{vitesse}")
    public ResponseEntity<List<Performance>> getPerformancesByMinVitesse(@PathVariable double vitesse) {
        try {
            List<Performance> performances = performanceImplement.getPerformancesByMinVitesse(vitesse);
            return new ResponseEntity<>(performances, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping("/min-endurance/{endurance}")
    public ResponseEntity<List<Performance>> getPerformancesByMinEndurance(@PathVariable double endurance) {
        try {
            List<Performance> performances = performanceImplement.getPerformancesByMinEndurance(endurance);
            return new ResponseEntity<>(performances, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping("/min-force/{force}")
    public ResponseEntity<List<Performance>> getPerformancesByMinForce(@PathVariable double force) {
        try {
            List<Performance> performances = performanceImplement.getPerformancesByMinForce(force);
            return new ResponseEntity<>(performances, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping("/indicateur-specifique")
    public ResponseEntity<List<Performance>> getPerformancesByIndicateurSpecifique(
            @RequestParam String indicateur,
            @RequestParam double valeur) {
        try {
            List<Performance> performances = performanceImplement.getPerformancesByIndicateurSpecifique(indicateur, valeur);
            return new ResponseEntity<>(performances, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}