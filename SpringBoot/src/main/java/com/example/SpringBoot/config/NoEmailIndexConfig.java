package com.example.SpringBoot.config;

import com.example.SpringBoot.entities.*;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.core.mapping.event.AbstractMongoEventListener;
import org.springframework.data.mongodb.core.mapping.event.BeforeConvertEvent;
import org.springframework.stereotype.Component;

@Configuration
public class NoEmailIndexConfig {

    /**
     * This event listener ensures that before saving any document in role-specific collections,
     * only role-specific fields are kept, all common fields are removed
     */
    @Component
    public static class RoleCollectionEventListener extends AbstractMongoEventListener<Object> {

        @Override
        public void onBeforeConvert(BeforeConvertEvent<Object> event) {
            Object source = event.getSource();

            // For Athlete, Coach, StaffMedical, Admin - remove common fields
            if (source instanceof Athlete) {
                Athlete athlete = (Athlete) source;
                cleanAthleteBeforeSave(athlete);
            }
            else if (source instanceof Coach) {
                Coach coach = (Coach) source;
                cleanCoachBeforeSave(coach);
            }
            else if (source instanceof StaffMedical) {
                StaffMedical staff = (StaffMedical) source;
                cleanStaffBeforeSave(staff);
            }
            else if (source instanceof Admin) {
                Admin admin = (Admin) source;
                cleanAdminBeforeSave(admin);
            }
        }

        private void cleanAthleteBeforeSave(Athlete athlete) {
            // Garder seulement les champs spécifiques à Athlete
            String id = athlete.getId();
            String specialiteAthlete = athlete.getSpecialiteAthlete();
            Integer codeAthlete = athlete.getCodeAthlete();
            String coachId = athlete.getCoachId();

            // Réinitialiser l'objet
            // On ne peut pas directement réinitialiser ici car cela perturberait MongoDB
            // Mais on s'assure que les champs communs sont null
            athlete.setEmail(null);
            athlete.setNomComplet(null);
            athlete.setMotDePass(null);
            athlete.setImageUrl(null);
            athlete.setImagePublicId(null);
            athlete.setDocumentUrl(null);
            athlete.setDocumentPublicId(null);
            athlete.setDocumentName(null);
            athlete.setDocumentUploadDate(null);
            // Les booléens sont automatiquement false si non définis
        }

        private void cleanCoachBeforeSave(Coach coach) {
            coach.setEmail(null);
            coach.setNomComplet(null);
            coach.setMotDePass(null);
            coach.setImageUrl(null);
            coach.setImagePublicId(null);
            coach.setDocumentUrl(null);
            coach.setDocumentPublicId(null);
            coach.setDocumentName(null);
            coach.setDocumentUploadDate(null);
        }

        private void cleanStaffBeforeSave(StaffMedical staff) {
            staff.setEmail(null);
            staff.setNomComplet(null);
            staff.setMotDePass(null);
            staff.setImageUrl(null);
            staff.setImagePublicId(null);
            staff.setDocumentUrl(null);
            staff.setDocumentPublicId(null);
            staff.setDocumentName(null);
            staff.setDocumentUploadDate(null);
        }

        private void cleanAdminBeforeSave(Admin admin) {
            admin.setEmail(null);
            admin.setNomComplet(null);
            admin.setMotDePass(null);
            admin.setImageUrl(null);
            admin.setImagePublicId(null);
            admin.setDocumentUrl(null);
            admin.setDocumentPublicId(null);
            admin.setDocumentName(null);
            admin.setDocumentUploadDate(null);
        }
    }
}