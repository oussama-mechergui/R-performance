package com.example.SpringBoot.repositories;

import com.example.SpringBoot.entities.Conseil;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface ConseilRepo extends MongoRepository<Conseil,String> {
    List<Conseil> findByAthlete_Id(String id);

    List<Conseil> findByStaffMedical_Id(String id);
}
