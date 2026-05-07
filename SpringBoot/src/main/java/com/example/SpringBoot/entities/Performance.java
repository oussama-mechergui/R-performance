package com.example.SpringBoot.entities;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Document(collection = "performances")
public class Performance {

    @Id
    private String idPerformance;
    private Date date;
    private double vitesse;
    private double endurance;
    private double force;
    private Map<String, Double> indicateursSpecifiques;
    private Dashboard dashboard;

    // Constructeurs
    public Performance() {
        this.indicateursSpecifiques = new HashMap<>();
    }

    // Getters et Setters
    public String getIdPerformance() {
        return idPerformance;
    }

    public void setIdPerformance(String idPerformance) {
        this.idPerformance = idPerformance;
    }

    public Date getDate() {
        return date;
    }

    public void setDate(Date date) {
        this.date = date;
    }

    public double getVitesse() {
        return vitesse;
    }

    public void setVitesse(double vitesse) {
        this.vitesse = vitesse;
    }

    public double getEndurance() {
        return endurance;
    }

    public void setEndurance(double endurance) {
        this.endurance = endurance;
    }

    public double getForce() {
        return force;
    }

    public void setForce(double force) {
        this.force = force;
    }

    public Map<String, Double> getIndicateursSpecifiques() {
        return indicateursSpecifiques;
    }

    public void setIndicateursSpecifiques(Map<String, Double> indicateursSpecifiques) {
        this.indicateursSpecifiques = indicateursSpecifiques;
    }

    public Dashboard getDashboard() {
        return dashboard;
    }

    public void setDashboard(Dashboard dashboard) {
        this.dashboard = dashboard;
    }

    // Méthode utilitaire pour ajouter un indicateur
    public void addIndicateur(String key, Double value) {
        if (this.indicateursSpecifiques == null) {
            this.indicateursSpecifiques = new HashMap<>();
        }
        this.indicateursSpecifiques.put(key, value);
    }
}