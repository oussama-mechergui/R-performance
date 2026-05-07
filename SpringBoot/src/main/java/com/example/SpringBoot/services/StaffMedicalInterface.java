package com.example.SpringBoot.services;

import com.example.SpringBoot.entities.Conseil;
import com.example.SpringBoot.entities.StaffMedical;

import java.util.List;

public interface StaffMedicalInterface {

    // CRUD
    StaffMedical addStaff(StaffMedical staff);
    StaffMedical updateStaff(String id, StaffMedical staff);
    void deleteStaff(String id);
    StaffMedical getStaffById(String id);
    List<StaffMedical> getAllStaff();

    // Conseils
    Conseil addConseil(Conseil conseil, String staffId, String id);
    List<Conseil> getConseilsByAthleteId(String id);
    List<Conseil> getConseilsByStaffId(String id);
}
