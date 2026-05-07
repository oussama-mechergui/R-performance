package com.example.SpringBoot.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.*;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "athletes")
public class Athlete extends UserEntity {

    private String specialiteAthlete;
    private String coachId;

    @Indexed(unique = true)
    private int codeAthlete;

    // Override to prevent email from being indexed in this collection
    @Override
    @JsonIgnore
    public void setEmail(String email) {
        // Do nothing - never set email in role-specific collections
    }

    @Override
    public String getEmail() {
        // Ne pas retourner null, utiliser la méthode parente
        return super.getEmail();
    }

    public Athlete(String specialiteAthlete) {
        this.specialiteAthlete = specialiteAthlete;
        this.codeAthlete = (int) (Math.random() * 1000000);
    }
}