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
@Document(collection = "conseils")
public class Conseil {

    @Id
    private String idConseil;

    private List<String> list;

    private Date dateConseil;

    @DBRef
    private Athlete athlete;

    @DBRef
    private StaffMedical staffMedical;
}