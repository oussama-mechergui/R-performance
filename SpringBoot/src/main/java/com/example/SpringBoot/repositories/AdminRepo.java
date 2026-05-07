package com.example.SpringBoot.repositories;

import com.example.SpringBoot.entities.Admin;
import com.example.SpringBoot.entities.UserEntity;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface AdminRepo extends MongoRepository<Admin,String> {

}
