// payload/request/UpdateUserRequest.java
package com.example.SpringBoot.payload.request;

import lombok.Data;

@Data
public class UpdateUserRequest {
    // Common fields from UserEntity
    private String nomComplet;
    private String email;
    private String motDePass;

    // Athlete specific fields
    private String specialiteAthlete;
    private Integer codeAthlete;
    private String coachId;

    // Coach specific fields
    private String specialiteCoach;

    // Staff specific fields
    private String specialiteStaff;

    // Admin specific fields (none currently)
}