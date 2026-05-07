package com.example.SpringBoot.services;

import com.example.SpringBoot.entities.Conseil;
import java.util.List;

public interface ConseilInterface {
    Conseil addConseil(Conseil conseil);
    Conseil updateConseil(String id, Conseil conseil);
    void deleteConseil(String id);
    Conseil getConseilById(String id);
    List<Conseil> getAllConseils();
    List<Conseil> getConseilsByAthleteId(String athleteId);
    List<Conseil> getConseilsByStaffId(String staffId);
}