package com.example.SpringBoot.entities;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Getter
@Setter
@Document(collection = "users")
public class UserEntity {
    @Id
    private String id;

    private String nomComplet;

    @Indexed(unique = true)
    private String email;

    private String motDePass;
    private boolean verifie;
    private boolean active;
    private String role; // ATHLETE, COACH, STAFF, ADMIN

    // Image fields
    private String imageUrl;
    private String imagePublicId;

    private String documentUrl;
    private String documentPublicId;
    private boolean documentVerified;
    private String documentName;
    private String documentUploadDate;

    public UserEntity() {
    }

    public UserEntity(String id, String nomComplet, String email, String motDePass,
                      boolean verifie, boolean active, String imageUrl, String role) {
        this.id = id;
        this.nomComplet = nomComplet;
        this.email = email;
        this.motDePass = motDePass;
        this.verifie = verifie;
        this.active = active;
        this.imageUrl = imageUrl;
        this.role = role;
        this.documentVerified = false;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getNomComplet() {
        return nomComplet;
    }

    public void setNomComplet(String nomComplet) {
        this.nomComplet = nomComplet;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getMotDePass() {
        return motDePass;
    }

    public void setMotDePass(String motDePass) {
        this.motDePass = motDePass;
    }

    public boolean isVerifie() {
        return verifie;
    }

    public void setVerifie(boolean verifie) {
        this.verifie = verifie;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getImagePublicId() {
        return imagePublicId;
    }

    public void setImagePublicId(String imagePublicId) {
        this.imagePublicId = imagePublicId;
    }

    public String getDocumentUrl() {
        return documentUrl;
    }

    public void setDocumentUrl(String documentUrl) {
        this.documentUrl = documentUrl;
    }

    public String getDocumentPublicId() {
        return documentPublicId;
    }

    public void setDocumentPublicId(String documentPublicId) {
        this.documentPublicId = documentPublicId;
    }

    public boolean isDocumentVerified() {
        return documentVerified;
    }

    public void setDocumentVerified(boolean documentVerified) {
        this.documentVerified = documentVerified;
    }

    public String getDocumentName() {
        return documentName;
    }

    public void setDocumentName(String documentName) {
        this.documentName = documentName;
    }

    public String getDocumentUploadDate() {
        return documentUploadDate;
    }

    public void setDocumentUploadDate(String documentUploadDate) {
        this.documentUploadDate = documentUploadDate;
    }
}