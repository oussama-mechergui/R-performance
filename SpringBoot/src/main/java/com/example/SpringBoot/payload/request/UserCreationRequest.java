package com.example.SpringBoot.payload.request;

import lombok.Data;

@Data
public class UserCreationRequest {
    private String nomComplet;
    private String email;
    private String motDePass;
    // PAS DE ROLE ICI - juste les infos de base
}