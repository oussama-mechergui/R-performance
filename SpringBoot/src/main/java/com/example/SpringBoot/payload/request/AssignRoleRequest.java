package com.example.SpringBoot.payload.request;

import lombok.Data;

@Data
public class AssignRoleRequest {
    private String role; // ATHLETE, COACH, STAFF, ADMIN

    // Données spécifiques selon le rôle
    private String specialiteAthlete; // pour ATHLETE
    private String specialiteCoach;   // pour COACH
    private String specialiteStaff;   // pour STAFF
}