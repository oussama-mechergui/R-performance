package com.example.SpringBoot.serviceImplement;

import com.example.SpringBoot.entities.Performance;
import com.example.SpringBoot.repositories.PerformanceRepo;
import com.example.SpringBoot.services.PerformanceInterface;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.Map;

@Service
public class PerformanceImplement implements PerformanceInterface {

    @Autowired
    private PerformanceRepo performanceRepo;

    @Override
    public Performance addPerformance(Performance performance) {
        if (performance.getDate() == null) {
            performance.setDate(new Date());
        }

        System.out.println("=== SAVING PERFORMANCE ===");
        System.out.println("Dashboard ID: " + (performance.getDashboard() != null ?
                performance.getDashboard().getIdDashboard() : "null"));

        Map<String, Double> indicateurs = performance.getIndicateursSpecifiques();
        if (indicateurs != null && !indicateurs.isEmpty()) {
            System.out.println("Indicateurs to save (" + indicateurs.size() + "):");
            for (Map.Entry<String, Double> entry : indicateurs.entrySet()) {
                System.out.println("  - " + entry.getKey() + ": " + entry.getValue());
            }
        } else {
            System.out.println("WARNING: No indicateurs to save!");
        }

        Performance saved = performanceRepo.save(performance);

        System.out.println("Performance saved with ID: " + saved.getIdPerformance());
        System.out.println("Indicateurs after save: " + saved.getIndicateursSpecifiques());
        System.out.println("=== END SAVING PERFORMANCE ===");

        return saved;
    }

    @Override
    public Performance updatePerformance(String id, Performance performance) {
        Performance p = performanceRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Performance not found with id: " + id));

        p.setDate(performance.getDate());
        p.setVitesse(performance.getVitesse());
        p.setEndurance(performance.getEndurance());
        p.setForce(performance.getForce());
        p.setIndicateursSpecifiques(performance.getIndicateursSpecifiques());

        if (performance.getDashboard() != null) {
            p.setDashboard(performance.getDashboard());
        }

        return performanceRepo.save(p);
    }

    @Override
    public void deletePerformance(String id) {
        performanceRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Performance not found with id: " + id));
        performanceRepo.deleteById(id);
    }

    @Override
    public Performance getPerformanceById(String id) {
        return performanceRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Performance not found with id: " + id));
    }

    @Override
    public List<Performance> getAllPerformances() {
        return performanceRepo.findAll();
    }

    @Override
    public List<Performance> getPerformancesByDashboardId(String dashboardId) {
        return performanceRepo.findByDashboard_IdDashboard(dashboardId);
    }

    @Override
    public List<Performance> getPerformancesByDateRange(Date startDate, Date endDate) {
        return performanceRepo.findByDateBetween(startDate, endDate);
    }

    @Override
    public List<Performance> getPerformancesByMinVitesse(double vitesse) {
        return performanceRepo.findByVitesseGreaterThan(vitesse);
    }

    @Override
    public List<Performance> getPerformancesByMinEndurance(double endurance) {
        return performanceRepo.findByEnduranceGreaterThan(endurance);
    }

    @Override
    public List<Performance> getPerformancesByMinForce(double force) {
        return performanceRepo.findByForceGreaterThan(force);
    }

    @Override
    public List<Performance> getPerformancesByIndicateurSpecifique(String indicateur, double valeur) {
        return performanceRepo.findByIndicateurSpecifiqueGreaterThan(indicateur, valeur);
    }
}