package com.example.SpringBoot.controllers;

import com.example.SpringBoot.payload.response.MessageResponse;
import com.example.SpringBoot.serviceImplement.UserImplement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/notifications")
public class NotificationController {

    @Autowired
    private UserImplement userImplement;

    /**
     * Envoyer une notification d'activation de compte
     */
    @PostMapping("/account-activated")
    public ResponseEntity<?> sendAccountActivated(@RequestParam String email) {
        try {
            userImplement.sendAccountActivatedEmail(email);
            return ResponseEntity.ok(new MessageResponse("Email d'activation envoyé avec succès"));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(new MessageResponse("Erreur lors de l'envoi de l'email: " + e.getMessage()));
        }
    }

    /**
     * Envoyer une notification de désactivation de compte
     */
    @PostMapping("/account-deactivated")
    public ResponseEntity<?> sendAccountDeactivated(@RequestParam String email) {
        try {
            userImplement.sendAccountDeactivatedEmail(email);
            return ResponseEntity.ok(new MessageResponse("Email de désactivation envoyé avec succès"));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(new MessageResponse("Erreur lors de l'envoi de l'email: " + e.getMessage()));
        }
    }

    /**
     * Envoyer une notification de suppression de compte
     */
    @PostMapping("/account-deleted")
    public ResponseEntity<?> sendAccountDeleted(@RequestParam String email) {
        try {
            userImplement.sendAccountDeletedEmail(email);
            return ResponseEntity.ok(new MessageResponse("Email de suppression envoyé avec succès"));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(new MessageResponse("Erreur lors de l'envoi de l'email: " + e.getMessage()));
        }
    }
}