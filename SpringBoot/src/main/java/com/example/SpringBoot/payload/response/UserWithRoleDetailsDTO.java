// package com.example.SpringBoot.payload.response;

package com.example.SpringBoot.payload.response;

import lombok.Data;

@Data
public class UserWithRoleDetailsDTO {
    // Common fields from UserEntity
    private String id;
    private String nomComplet;
    private String email;
    private String motDePass;
    private boolean verifie;
    private boolean active;
    private String role;
    private String imageUrl;
    private String imagePublicId;
    private String documentUrl;
    private String documentPublicId;
    private boolean documentVerified;
    private String documentName;
    private String documentUploadDate;

    // Athlete specific fields
    private String specialiteAthlete;
    private Integer codeAthlete;
    private String coachId;

    // Coach specific fields
    private String specialiteCoach;
    private String staffId;

    // Staff specific fields
    private String specialiteStaff;
}