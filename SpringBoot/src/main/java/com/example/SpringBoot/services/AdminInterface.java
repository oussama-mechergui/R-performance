package com.example.SpringBoot.services;

import com.example.SpringBoot.entities.Admin;
import java.util.List;

public interface AdminInterface {

    Admin addAdmin(Admin admin);

    Admin updateAdmin(String id, Admin admin);

    void deleteAdmin(String id);

    Admin getAdminById(String id);

    List<Admin> getAllAdmins();
}
