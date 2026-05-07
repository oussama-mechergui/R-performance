package com.example.SpringBoot.repositories;

import com.example.SpringBoot.entities.UserEntity;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.util.List;
import java.util.Optional;

public interface UserRepo extends MongoRepository<UserEntity, String> {
    Optional<UserEntity> findByEmail(String email);

    List<UserEntity> findByRole(String role);

    @Query("{ 'role': ?0, 'active': ?1 }")
    List<UserEntity> findByRoleAndActive(String role, boolean active);

    boolean existsByEmail(String email);
}