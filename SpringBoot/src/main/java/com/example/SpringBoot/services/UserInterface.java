package com.example.SpringBoot.services;

import com.example.SpringBoot.entities.*;
import com.example.SpringBoot.payload.request.UserCreationRequest;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;
import java.util.Map;

public interface UserInterface {
    // Gestion des comptes utilisateurs
    UserEntity createUser(UserCreationRequest request);
    UserEntity updateUser(String id, UserEntity user);
    void deleteUser(String id);
    UserEntity getUserById(String id);
    List<UserEntity> getAllUsers();
    UserEntity getUserByEmail(String email);

    // Gestion des rôles
    UserEntity changeUserRole(String id, String newRole);
    List<UserEntity> getUsersByRole(String role);

    // Activation/Désactivation
    UserEntity activateUser(String id);
    UserEntity deactivateUser(String id);

    // Méthodes spécifiques pour les données des acteurs
    Athlete getAthleteDetails(String userId);
    Coach getCoachDetails(String userId);
    StaffMedical getStaffDetails(String userId);

    // Méthodes pour les images et documents
    UserEntity updateUserProfileImage(String id, String imageUrl, String imagePublicId);
    UserEntity updateUserDocument(String id, String documentUrl, String documentPublicId, String documentName);
    Map<String, Object> getUserDocument(String id);

    // Email methods
    void sendVerificationCode(String email);
    UserEntity verifyCode(String email, String code);
    String generateResetToken(String email);
    void resetPassword(String email, String newPassword);
    void sendPasswordResetEmail(String email, String resetLink);
}