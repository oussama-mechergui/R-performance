package com.example.SpringBoot.repositories;

import com.example.SpringBoot.entities.Athlete;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import java.util.List;
import java.util.Optional;

public interface AthleteRepo extends MongoRepository<Athlete, String> {
    boolean existsByCodeAthlete(int codeAthlete);
    List<Athlete> findByCoachId(String coachId);
    @Query("{ 'coachId': ?0 }")
    List<Athlete> findAthletesByCoachId(String coachId);
    Optional<Athlete> findByCodeAthlete(int codeAthlete);


    @Query(value = "{'id': ?0}", fields = "{'specialiteCoach': 1}")
    AthleteProjection findCoachSpecialityById(String coachId);

    interface AthleteProjection {
        String getSpecialiteCoach();
    }
}