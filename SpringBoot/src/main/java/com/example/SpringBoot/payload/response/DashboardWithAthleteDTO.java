package com.example.SpringBoot.payload.response;

import com.example.SpringBoot.entities.Dashboard;
import lombok.Data;

@Data
public class DashboardWithAthleteDTO {
    private Dashboard dashboard;
    private String athleteNomComplet;
    private String athleteEmail;
    private String athleteSpecialite;
    private Integer athleteCode;
}