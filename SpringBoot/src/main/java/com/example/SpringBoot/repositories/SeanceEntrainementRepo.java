package com.example.SpringBoot.repositories;

import com.example.SpringBoot.entities.SeanceEntrainement;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface SeanceEntrainementRepo extends MongoRepository<SeanceEntrainement,String> {
    List<SeanceEntrainement> findByAthletes_Id(String id);
    List<SeanceEntrainement> findByCoach_Id(String id);
    List<SeanceEntrainement> findByCoach_IdOrderByDateDesc(String coachId);
}