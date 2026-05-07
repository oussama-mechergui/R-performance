package com.example.SpringBoot.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.*;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "coachs")
public class Coach extends UserEntity {

    private String specialiteCoach;

    private String staffId;

    // Override to prevent email from being indexed in this collection
    @Override
    @JsonIgnore
    public void setEmail(String email) {
        // Do nothing - never set email in role-specific collections
    }

    @Override
    @JsonIgnore
    public String getEmail() {
        return null;
    }
}