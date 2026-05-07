package com.example.SpringBoot.serviceImplement;

import com.example.SpringBoot.entities.Conseil;
import com.example.SpringBoot.entities.Athlete;
import com.example.SpringBoot.entities.StaffMedical;
import com.example.SpringBoot.repositories.ConseilRepo;
import com.example.SpringBoot.repositories.AthleteRepo;
import com.example.SpringBoot.repositories.StaffMedicalRepo;
import com.example.SpringBoot.services.ConseilInterface;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ConseilImplement implements ConseilInterface {

    @Autowired
    private ConseilRepo conseilRepo;

    @Autowired
    private AthleteRepo athleteRepo;

    @Autowired
    private StaffMedicalRepo staffRepo;

    @Override
    public Conseil addConseil(Conseil conseil) {
        if (conseil.getAthlete() != null && conseil.getAthlete().getId() != null) {
            Athlete athlete = athleteRepo.findById(conseil.getAthlete().getId())
                    .orElseThrow(() -> new RuntimeException("Athlete not found with id: " + conseil.getAthlete().getId()));
            conseil.setAthlete(athlete);
        }

        if (conseil.getStaffMedical() != null && conseil.getStaffMedical().getId() != null) {
            StaffMedical staff = staffRepo.findById(conseil.getStaffMedical().getId())
                    .orElseThrow(() -> new RuntimeException("Staff not found with id: " + conseil.getStaffMedical().getId()));
            conseil.setStaffMedical(staff);
        }

        return conseilRepo.save(conseil);
    }

    @Override
    public Conseil updateConseil(String id, Conseil conseil) {
        Conseil c = conseilRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Conseil not found with id: " + id));

        if (conseil.getList() != null) c.setList(conseil.getList());

        if (conseil.getAthlete() != null && conseil.getAthlete().getId() != null) {
            Athlete athlete = athleteRepo.findById(conseil.getAthlete().getId())
                    .orElseThrow(() -> new RuntimeException("Athlete not found"));
            c.setAthlete(athlete);
        }

        if (conseil.getStaffMedical() != null && conseil.getStaffMedical().getId() != null) {
            StaffMedical staff = staffRepo.findById(conseil.getStaffMedical().getId())
                    .orElseThrow(() -> new RuntimeException("Staff not found"));
            c.setStaffMedical(staff);
        }

        return conseilRepo.save(c);
    }

    @Override
    public void deleteConseil(String id) {
        conseilRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Conseil not found with id: " + id));
        conseilRepo.deleteById(id);
    }

    @Override
    public Conseil getConseilById(String id) {
        return conseilRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Conseil not found with id: " + id));
    }

    @Override
    public List<Conseil> getAllConseils() {
        return conseilRepo.findAll();
    }

    @Override
    public List<Conseil> getConseilsByAthleteId(String athleteId) {
        athleteRepo.findById(athleteId)
                .orElseThrow(() -> new RuntimeException("Athlete not found with id: " + athleteId));
        return conseilRepo.findByAthlete_Id(athleteId);
    }

    @Override
    public List<Conseil> getConseilsByStaffId(String staffId) {
        staffRepo.findById(staffId)
                .orElseThrow(() -> new RuntimeException("Staff not found with id: " + staffId));
        return conseilRepo.findByStaffMedical_Id(staffId);
    }
}