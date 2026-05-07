package com.example.SpringBoot.entities;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.DBRef;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Date;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "mesures_temporelles")
public class MesureTemporelle {

    @Id
    private String idMesure;

    private Date dateMesure;
    private String typeMesure;
    private Double poids;
    private Double taille;
    private Double imc;
    private Double pourcentageMG;
    private Map<String, Object> donneesSpecifiques;
    private String remarque;

    @DBRef
    private Dashboard dashboard;
}