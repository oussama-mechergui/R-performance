package com.example.SpringBoot.repositories;

import com.example.SpringBoot.entities.Coach;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import java.util.List;

public interface CoachRepo extends MongoRepository<Coach, String> {
    List<Coach> findBySpecialiteCoach(String specialiteCoach);

    @Query("{ 'specialiteCoach': { $regex: ?0, $options: 'i' } }")
    List<Coach> findBySpecialiteCoachIgnoreCase(String specialiteCoach);


}