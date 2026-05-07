package com.example.SpringBoot.repositories;

import com.example.SpringBoot.entities.StaffMedical;
import com.example.SpringBoot.entities.UserEntity;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface StaffMedicalRepo extends MongoRepository<StaffMedical, String> {
}
