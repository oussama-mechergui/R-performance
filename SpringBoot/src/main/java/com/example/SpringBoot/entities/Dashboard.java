package com.example.SpringBoot.entities;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.DBRef;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "dashboards")
public class Dashboard {

    @Id
    private String idDashboard;

    private String licence;
    private String nomAthlete;
    private Date dateNaissance;
    private int age;
    private String catégorie;
    private String poste;
    private String saison;
    private String niveau;
    private String sexe;
    private Double taille;
    private Double poids;

    @DBRef
    private Athlete athlete;
}