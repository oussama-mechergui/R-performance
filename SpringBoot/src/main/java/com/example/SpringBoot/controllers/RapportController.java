package com.example.SpringBoot.controllers;

import com.example.SpringBoot.entities.Rapport;
import com.example.SpringBoot.serviceImplement.RapportImplement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Calendar;
import java.util.Date;
import java.util.List;

@RestController
@RequestMapping("/rapports")
@CrossOrigin(origins = "http://localhost:4200", allowCredentials = "true") // ← CORRIGÉ
public class RapportController {

    @Autowired
    private RapportImplement rapportService;

    // ========== RAPPORT AVEC DATES PERSONNALISÉES ==========
    @PostMapping("/generer/{athleteId}")
    public ResponseEntity<Rapport> genererRapport(
            @PathVariable String athleteId,
            @RequestParam String typeRapport,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") Date dateDebut,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") Date dateFin) {

        try {
            Rapport rapport = rapportService.genererRapport(athleteId, typeRapport, dateDebut, dateFin);
            return new ResponseEntity<>(rapport, HttpStatus.CREATED);
        } catch (Exception e) {
            e.printStackTrace();
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // ========== RAPPORT AVEC DURÉE PRÉDÉFINIE ==========
    @PostMapping("/generer/{athleteId}/periode")
    public ResponseEntity<Rapport> genererRapportParPeriode(
            @PathVariable String athleteId,
            @RequestParam String typeRapport,
            @RequestParam String periode) {

        try {
            Date dateFin = new Date();
            Date dateDebut = calculerDateDebut(periode, dateFin);

            Rapport rapport = rapportService.genererRapport(athleteId, typeRapport, dateDebut, dateFin);
            return new ResponseEntity<>(rapport, HttpStatus.CREATED);
        } catch (Exception e) {
            e.printStackTrace();
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // ========== RAPPORT PAR SAISON ==========
    @PostMapping("/generer/{athleteId}/saison")
    public ResponseEntity<Rapport> genererRapportParSaison(
            @PathVariable String athleteId,
            @RequestParam String typeRapport,
            @RequestParam String saison) {

        try {
            String[] annees = saison.split("/");
            int anneeDebut = Integer.parseInt(annees[0]);
            int anneeFin = Integer.parseInt(annees[1]);

            Calendar cal = Calendar.getInstance();
            cal.set(anneeDebut, Calendar.JULY, 1, 0, 0, 0);
            Date dateDebut = cal.getTime();

            cal.set(anneeFin, Calendar.JUNE, 30, 23, 59, 59);
            Date dateFin = cal.getTime();

            Rapport rapport = rapportService.genererRapport(athleteId, typeRapport, dateDebut, dateFin);
            return new ResponseEntity<>(rapport, HttpStatus.CREATED);
        } catch (Exception e) {
            e.printStackTrace();
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // ========== RAPPORT COMPLET ==========
    @PostMapping("/generer/{athleteId}/complet")
    public ResponseEntity<Rapport> genererRapportComplet(
            @PathVariable String athleteId,
            @RequestParam String typeRapport) {

        try {
            Date dateDebut = new Date(0);
            Date dateFin = new Date();

            Rapport rapport = rapportService.genererRapport(athleteId, typeRapport, dateDebut, dateFin);
            return new ResponseEntity<>(rapport, HttpStatus.CREATED);
        } catch (Exception e) {
            e.printStackTrace();
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // ========== EXPORT PDF ==========
    @GetMapping("/export/pdf/{id}")
    public ResponseEntity<byte[]> exporterPDF(@PathVariable String id) {
        try {
            byte[] pdfContent = rapportService.exporterRapportPDF(id);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "rapport_" + id + ".pdf");

            return new ResponseEntity<>(pdfContent, headers, HttpStatus.OK);
        } catch (Exception e) {
            e.printStackTrace();
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // ========== EXPORT WORD ==========
    @GetMapping("/export/word/{id}")
    public ResponseEntity<byte[]> exporterWord(@PathVariable String id) {
        try {
            byte[] wordContent = rapportService.exporterRapportWord(id);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            headers.setContentDispositionFormData("attachment", "rapport_" + id + ".docx");

            return new ResponseEntity<>(wordContent, headers, HttpStatus.OK);
        } catch (Exception e) {
            e.printStackTrace();
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // ========== AUTRES ENDPOINTS ==========
    @GetMapping("/athlete/{athleteId}")
    public ResponseEntity<List<Rapport>> getRapportsByAthleteId(@PathVariable String athleteId) {
        try {
            List<Rapport> rapports = rapportService.getRapportsByAthleteId(athleteId);
            return new ResponseEntity<>(rapports, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<Rapport> getRapportById(@PathVariable String id) {
        try {
            Rapport rapport = rapportService.getRapportById(id);
            return new ResponseEntity<>(rapport, HttpStatus.OK);
        } catch (RuntimeException e) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<HttpStatus> deleteRapport(@PathVariable String id) {
        try {
            rapportService.deleteRapport(id);
            return new ResponseEntity<>(HttpStatus.NO_CONTENT);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    private Date calculerDateDebut(String periode, Date dateFin) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(dateFin);

        switch (periode) {
            case "7J": cal.add(Calendar.DAY_OF_MONTH, -7); break;
            case "30J": cal.add(Calendar.DAY_OF_MONTH, -30); break;
            case "3M": cal.add(Calendar.MONTH, -3); break;
            case "6M": cal.add(Calendar.MONTH, -6); break;
            case "1A": cal.add(Calendar.YEAR, -1); break;
            default: throw new IllegalArgumentException("Période non reconnue: " + periode);
        }

        return cal.getTime();
    }
}