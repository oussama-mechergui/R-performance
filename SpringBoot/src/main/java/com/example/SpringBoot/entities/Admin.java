package com.example.SpringBoot.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Document(collection = "admins")
public class Admin extends UserEntity {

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