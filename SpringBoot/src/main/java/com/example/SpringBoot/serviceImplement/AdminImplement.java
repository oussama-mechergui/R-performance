package com.example.SpringBoot.serviceImplement;

import com.example.SpringBoot.entities.Admin;
import com.example.SpringBoot.repositories.AdminRepo;
import com.example.SpringBoot.services.AdminInterface;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class AdminImplement implements AdminInterface {

    @Autowired
    private AdminRepo adminRepo;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public Admin addAdmin(Admin admin) {
        // Only set specific fields - no password encoding here
        return adminRepo.save(admin);
    }

    @Override
    public Admin updateAdmin(String id, Admin admin) {
        Admin existing = adminRepo.findById(id).orElseThrow();
        // No specific fields to update for Admin
        return adminRepo.save(existing);
    }

    @Override
    public void deleteAdmin(String id) {
        adminRepo.deleteById(id);
    }

    @Override
    public Admin getAdminById(String id) {
        return adminRepo.findById(id).orElseThrow();
    }

    @Override
    public List<Admin> getAllAdmins() {
        return adminRepo.findAll();
    }

    // Note: Image and document methods removed from AdminImplement
}