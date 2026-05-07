package com.example.SpringBoot.controllers;

import com.example.SpringBoot.entities.MesureTemporelle;
import com.example.SpringBoot.serviceImplement.MesureTemporelleImplement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.List;

@RestController
@RequestMapping("/mesures")
public class MesureTemporelleController {

    @Autowired
    private MesureTemporelleImplement mesureTemporelleImplement;

    @PostMapping("/addMesure")
    public ResponseEntity<MesureTemporelle> addMesure(@RequestBody MesureTemporelle mesure) {
        try {
            MesureTemporelle newMesure = mesureTemporelleImplement.addMesure(mesure);
            return new ResponseEntity<>(newMesure, HttpStatus.CREATED);
        } catch (Exception e) {
            e.printStackTrace();
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @PutMapping("/updateMesure/{id}")
    public ResponseEntity<MesureTemporelle> updateMesure(@PathVariable String id, @RequestBody MesureTemporelle mesure) {
        try {
            MesureTemporelle updatedMesure = mesureTemporelleImplement.updateMesure(id, mesure);
            return new ResponseEntity<>(updatedMesure, HttpStatus.OK);
        } catch (RuntimeException e) {
            if (e.getMessage().contains("not found")) {
                return new ResponseEntity<>(HttpStatus.NOT_FOUND);
            }
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @DeleteMapping("/deleteMesure/{id}")
    public ResponseEntity<HttpStatus> deleteMesure(@PathVariable String id) {
        try {
            mesureTemporelleImplement.deleteMesure(id);
            return new ResponseEntity<>(HttpStatus.NO_CONTENT);
        } catch (RuntimeException e) {
            if (e.getMessage().contains("not found")) {
                return new ResponseEntity<>(HttpStatus.NOT_FOUND);
            }
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping("/getMesureById/{id}")
    public ResponseEntity<MesureTemporelle> getMesureById(@PathVariable String id) {
        try {
            MesureTemporelle mesure = mesureTemporelleImplement.getMesureById(id);
            return new ResponseEntity<>(mesure, HttpStatus.OK);
        } catch (RuntimeException e) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
    }

    @GetMapping("/getAllMesures")
    public ResponseEntity<List<MesureTemporelle>> getAllMesures() {
        try {
            List<MesureTemporelle> mesures = mesureTemporelleImplement.getAllMesures();
            return new ResponseEntity<>(mesures, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping("/dashboard/{dashboardId}")
    public ResponseEntity<List<MesureTemporelle>> getMesuresByDashboardId(@PathVariable String dashboardId) {
        try {
            System.out.println("=== GET MESURES BY DASHBOARD ID ===");
            System.out.println("Dashboard ID: " + dashboardId);

            List<MesureTemporelle> mesures = mesureTemporelleImplement.getMesuresByDashboardId(dashboardId);

            System.out.println("Mesures found: " + mesures.size());
            if (!mesures.isEmpty()) {
                System.out.println("First mesure - poids: " + mesures.get(0).getPoids());
                System.out.println("First mesure - imc: " + mesures.get(0).getImc());
                System.out.println("First mesure - date: " + mesures.get(0).getDateMesure());
            }

            return new ResponseEntity<>(mesures, HttpStatus.OK);
        } catch (RuntimeException e) {
            System.err.println("Mesures error: " + e.getMessage());
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
    }

    @GetMapping("/type/{typeMesure}")
    public ResponseEntity<List<MesureTemporelle>> getMesuresByType(@PathVariable String typeMesure) {
        try {
            List<MesureTemporelle> mesures = mesureTemporelleImplement.getMesuresByType(typeMesure);
            return new ResponseEntity<>(mesures, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping("/date-range")
    public ResponseEntity<List<MesureTemporelle>> getMesuresByDateRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) Date startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) Date endDate) {
        try {
            List<MesureTemporelle> mesures = mesureTemporelleImplement.getMesuresByDateRange(startDate, endDate);
            return new ResponseEntity<>(mesures, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping("/dashboard/{dashboardId}/type/{typeMesure}")
    public ResponseEntity<List<MesureTemporelle>> getMesuresByDashboardAndType(
            @PathVariable String dashboardId,
            @PathVariable String typeMesure) {
        try {
            List<MesureTemporelle> mesures = mesureTemporelleImplement.getMesuresByDashboardAndType(dashboardId, typeMesure);
            return new ResponseEntity<>(mesures, HttpStatus.OK);
        } catch (RuntimeException e) {
            if (e.getMessage().contains("not found")) {
                return new ResponseEntity<>(HttpStatus.NOT_FOUND);
            }
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping("/poids-greater-than/{poids}")
    public ResponseEntity<List<MesureTemporelle>> getMesuresWithPoidsGreaterThan(@PathVariable Double poids) {
        try {
            List<MesureTemporelle> mesures = mesureTemporelleImplement.getMesuresWithPoidsGreaterThan(poids);
            return new ResponseEntity<>(mesures, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping("/imc-greater-than/{imc}")
    public ResponseEntity<List<MesureTemporelle>> getMesuresWithIMCGreaterThan(@PathVariable Double imc) {
        try {
            List<MesureTemporelle> mesures = mesureTemporelleImplement.getMesuresWithIMCGreaterThan(imc);
            return new ResponseEntity<>(mesures, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping("/pourcentage-mg-greater-than/{pourcentageMG}")
    public ResponseEntity<List<MesureTemporelle>> getMesuresWithPourcentageMGGreaterThan(@PathVariable Double pourcentageMG) {
        try {
            List<MesureTemporelle> mesures = mesureTemporelleImplement.getMesuresWithPourcentageMGGreaterThan(pourcentageMG);
            return new ResponseEntity<>(mesures, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping("/donnees-specifiques")
    public ResponseEntity<List<MesureTemporelle>> getMesuresByDonneeSpecifique(
            @RequestParam String cle,
            @RequestParam Object valeur) {
        try {
            List<MesureTemporelle> mesures = mesureTemporelleImplement.getMesuresByDonneeSpecifique(cle, valeur);
            return new ResponseEntity<>(mesures, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping("/dashboard/{dashboardId}/derniere")
    public ResponseEntity<MesureTemporelle> getDerniereMesureByDashboardId(@PathVariable String dashboardId) {
        try {
            MesureTemporelle mesure = mesureTemporelleImplement.getDerniereMesureByDashboardId(dashboardId);
            return new ResponseEntity<>(mesure, HttpStatus.OK);
        } catch (RuntimeException e) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
    }

    @GetMapping("/dashboard/{dashboardId}/type/{typeMesure}/derniere")
    public ResponseEntity<MesureTemporelle> getDerniereMesureByDashboardAndType(
            @PathVariable String dashboardId,
            @PathVariable String typeMesure) {
        try {
            MesureTemporelle mesure = mesureTemporelleImplement.getDerniereMesureByDashboardAndType(dashboardId, typeMesure);
            return new ResponseEntity<>(mesure, HttpStatus.OK);
        } catch (RuntimeException e) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
    }

    @GetMapping("/dashboard/{dashboardId}/recentes")
    public ResponseEntity<List<MesureTemporelle>> getMesuresRecentesByDashboardId(
            @PathVariable String dashboardId,
            @RequestParam(defaultValue = "5") int limit) {
        try {
            List<MesureTemporelle> mesures = mesureTemporelleImplement.getMesuresRecentesByDashboardId(dashboardId, limit);
            return new ResponseEntity<>(mesures, HttpStatus.OK);
        } catch (RuntimeException e) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
    }

    @GetMapping("/dashboard/{dashboardId}/count")
    public ResponseEntity<Long> countMesuresByDashboardId(@PathVariable String dashboardId) {
        try {
            Long count = mesureTemporelleImplement.countMesuresByDashboardId(dashboardId);
            return new ResponseEntity<>(count, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @DeleteMapping("/dashboard/{dashboardId}")
    public ResponseEntity<HttpStatus> deleteAllMesuresByDashboardId(@PathVariable String dashboardId) {
        try {
            mesureTemporelleImplement.deleteAllMesuresByDashboardId(dashboardId);
            return new ResponseEntity<>(HttpStatus.NO_CONTENT);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}