package com.example.SpringBoot.entities;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.DBRef;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Date;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "seances")
public class SeanceEntrainement {

    @Id
    private String idSeanceEntrainement;

    private String titre;
    private Date date;
    private String heure;
    private Integer duree; // in minutes
    private Integer intensite; // percentage
    private String typeSeance; // Cardio, Renforcement, etc.
    private List<String> exercices;
    private String notes;
    private Boolean completed;

    @DBRef(lazy = true)  // Add lazy loading to prevent circular references
    private Coach coach;

    @DBRef(lazy = true)  // Add lazy loading to prevent circular references
    private List<Athlete> athletes;
}