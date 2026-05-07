package com.example.SpringBoot.controllers;

import com.example.SpringBoot.entities.Conseil;
import com.example.SpringBoot.serviceImplement.ConseilImplement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/conseils")
public class ConseilController {

    @Autowired
    private ConseilImplement conseilImplement;

    @PostMapping("/addConseil")
    public ResponseEntity<Conseil> addConseil(@RequestBody Conseil conseil) {
        try {
            Conseil newConseil = conseilImplement.addConseil(conseil);
            return new ResponseEntity<>(newConseil, HttpStatus.CREATED);
        } catch (Exception e) {
            e.printStackTrace();
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @PutMapping("/updateConseil/{id}")
    public ResponseEntity<Conseil> updateConseil(@PathVariable String id, @RequestBody Conseil conseil) {
        try {
            Conseil updatedConseil = conseilImplement.updateConseil(id, conseil);
            return new ResponseEntity<>(updatedConseil, HttpStatus.OK);
        } catch (RuntimeException e) {
            if (e.getMessage().contains("not found")) {
                return new ResponseEntity<>(HttpStatus.NOT_FOUND);
            }
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @DeleteMapping("/deleteConseil/{id}")
    public ResponseEntity<HttpStatus> deleteConseil(@PathVariable String id) {
        try {
            conseilImplement.deleteConseil(id);
            return new ResponseEntity<>(HttpStatus.NO_CONTENT);
        } catch (RuntimeException e) {
            if (e.getMessage().contains("not found")) {
                return new ResponseEntity<>(HttpStatus.NOT_FOUND);
            }
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping("/getConseilById/{id}")
    public ResponseEntity<Conseil> getConseilById(@PathVariable String id) {
        try {
            Conseil conseil = conseilImplement.getConseilById(id);
            return new ResponseEntity<>(conseil, HttpStatus.OK);
        } catch (RuntimeException e) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
    }

    @GetMapping("/getAllConseils")
    public ResponseEntity<List<Conseil>> getAllConseils() {
        try {
            List<Conseil> conseils = conseilImplement.getAllConseils();
            return new ResponseEntity<>(conseils, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping("/athlete/{athleteId}")
    public ResponseEntity<List<Conseil>> getConseilsByAthleteId(@PathVariable String athleteId) {
        try {
            System.out.println("=== GET CONSEILS BY ATHLETE ID ===");
            System.out.println("Athlete ID: " + athleteId);

            List<Conseil> conseils = conseilImplement.getConseilsByAthleteId(athleteId);

            System.out.println("Conseils found: " + conseils.size());
            if (!conseils.isEmpty()) {
                System.out.println("First conseil list: " + conseils.get(0).getList());
            }

            return new ResponseEntity<>(conseils, HttpStatus.OK);
        } catch (Exception e) {
            System.err.println("Conseils error: " + e.getMessage());
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping("/staff/{staffId}")
    public ResponseEntity<List<Conseil>> getConseilsByStaffId(@PathVariable String staffId) {
        try {
            List<Conseil> conseils = conseilImplement.getConseilsByStaffId(staffId);
            return new ResponseEntity<>(conseils, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}