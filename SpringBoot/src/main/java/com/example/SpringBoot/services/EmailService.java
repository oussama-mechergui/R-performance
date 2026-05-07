package com.example.SpringBoot.services;

import com.example.SpringBoot.entities.Athlete;
import com.example.SpringBoot.entities.SeanceEntrainement;
import com.example.SpringBoot.entities.UserEntity;
import com.example.SpringBoot.repositories.AthleteRepo;
import com.example.SpringBoot.repositories.SeanceEntrainementRepo;
import com.example.SpringBoot.repositories.UserRepo;
import com.itextpdf.kernel.colors.DeviceGray;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.mail.internet.MimeMessage;
import java.io.ByteArrayOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

@Service
public class EmailService {

    @Autowired
    private JavaMailSender mailSender;

    @Autowired
    private AthleteRepo athleteRepo;

    @Autowired
    private SeanceEntrainementRepo seanceRepo;

    @Autowired
    private UserRepo userRepo;

    @Value("${spring.mail.username:}")
    private String fromEmail;

    private static final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy");
    private static final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm");

    /**
     * Envoyer un email avec le planning des séances en PDF
     */
    @Transactional
    public void sendSeancesPlanAsPDF(String athleteId, String coachName, Date startDate, Date endDate) throws Exception {
        System.out.println("=== Sending email with PDF ===");
        System.out.println("Athlete ID: " + athleteId);
        System.out.println("Coach Name: " + coachName);

        // Vérifier la configuration email
        if (fromEmail == null || fromEmail.isEmpty()) {
            throw new Exception("Configuration email manquante. Veuillez configurer spring.mail.username dans application.properties");
        }

        // Récupérer l'athlète de la collection athletes
        Athlete athlete = athleteRepo.findById(athleteId)
                .orElseThrow(() -> new RuntimeException("Athlète non trouvé: " + athleteId));

        // Récupérer l'utilisateur de la collection users pour avoir l'email et le nom complet
        UserEntity user = userRepo.findById(athleteId)
                .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé: " + athleteId));

        // Fusionner les données
        String athleteEmail = user.getEmail();
        String athleteName = user.getNomComplet() != null ? user.getNomComplet() : athlete.getNomComplet();

        System.out.println("Athlete found: " + athleteName);
        System.out.println("Athlete email: " + athleteEmail);

        // Vérifier que l'email existe
        if (athleteEmail == null || athleteEmail.isEmpty()) {
            throw new Exception("L'email de l'athlète n'est pas disponible dans la base de données");
        }

        // Récupérer les séances de l'athlète
        List<SeanceEntrainement> seances = seanceRepo.findByAthletes_Id(athleteId);
        System.out.println("Total seances found: " + seances.size());

        // Filtrer par période si spécifiée
        if (startDate != null && endDate != null) {
            final Date start = startDate;
            final Date end = endDate;
            seances = seances.stream()
                    .filter(s -> {
                        if (s.getDate() == null) return false;
                        return !s.getDate().before(start) && !s.getDate().after(end);
                    })
                    .toList();
            System.out.println("Filtered seances: " + seances.size());
        }

        // Vérifier qu'il y a des séances
        if (seances.isEmpty()) {
            throw new Exception("Aucune séance trouvée pour la période sélectionnée");
        }

        // Générer le PDF avec les données de l'athlète
        byte[] pdfBytes = generateSeancesPDF(athlete, user, seances, coachName, startDate, endDate);
        System.out.println("PDF generated, size: " + pdfBytes.length + " bytes");

        // Envoyer l'email
        sendEmailWithPDF(athleteEmail, athleteName, pdfBytes, coachName);
        System.out.println("Email sent successfully!");
    }

    /**
     * Générer le PDF du planning des séances avec statut (Terminée / À venir)
     */
    private byte[] generateSeancesPDF(Athlete athlete, UserEntity user, List<SeanceEntrainement> seances,
                                      String coachName, Date startDate, Date endDate) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();

        try {
            PdfWriter writer = new PdfWriter(baos);
            PdfDocument pdfDoc = new PdfDocument(writer);
            Document document = new Document(pdfDoc);
            document.setMargins(40, 40, 40, 40);

            // Titre
            Paragraph title = new Paragraph("PLANNING D'ENTRAÎNEMENT")
                    .setFontSize(20)
                    .setBold()
                    .setTextAlignment(TextAlignment.CENTER);
            document.add(title);
            document.add(new Paragraph("\n"));

            // Informations de l'athlète
            document.add(new Paragraph("Informations de l'athlète")
                    .setFontSize(14)
                    .setBold());
            document.add(new Paragraph("Nom: " + (user.getNomComplet() != null ? user.getNomComplet() : "Non spécifié")));
            document.add(new Paragraph("Spécialité: " + (athlete.getSpecialiteAthlete() != null ? athlete.getSpecialiteAthlete() : "Non spécifiée")));
            if (athlete.getCodeAthlete() != 0) {
                document.add(new Paragraph("Code Athlète: " + athlete.getCodeAthlete()));
            }
            document.add(new Paragraph("\n"));

            // Période
            if (startDate != null && endDate != null) {
                document.add(new Paragraph("Période: du " + dateFormat.format(startDate) +
                        " au " + dateFormat.format(endDate)));
                document.add(new Paragraph("\n"));
            } else {
                document.add(new Paragraph("Période: Toutes les séances"));
                document.add(new Paragraph("\n"));
            }

            // Coach
            document.add(new Paragraph("Préparé par: " + (coachName != null ? coachName : "Coach")));
            document.add(new Paragraph("Date d'édition: " + dateFormat.format(new Date())));
            document.add(new Paragraph("\n"));

            // Tableau des séances avec la colonne Statut
            document.add(new Paragraph("Détail des séances")
                    .setFontSize(14)
                    .setBold());
            document.add(new Paragraph("\n"));

            // Créer le tableau avec 7 colonnes
            Table table = new Table(UnitValue.createPercentArray(new float[]{12, 10, 8, 8, 12, 25, 10}))
                    .useAllAvailableWidth();

            // En-têtes avec la colonne Statut
            String[] headers = {"Date", "Heure", "Durée", "Intensité", "Type", "Exercices", "Statut"};
            for (String header : headers) {
                Cell cell = new Cell().add(new Paragraph(header).setBold());
                cell.setBackgroundColor(new DeviceGray(0.9f));
                table.addCell(cell);
            }

            // Données des séances
            int completedCount = 0;
            int notStartedCount = 0;

            for (SeanceEntrainement seance : seances) {
                // Date
                table.addCell(seance.getDate() != null ? dateFormat.format(seance.getDate()) : "-");

                // Heure
                String heure = "-";
                if (seance.getHeure() != null && !seance.getHeure().isEmpty()) {
                    heure = seance.getHeure();
                }
                table.addCell(heure);

                // Durée
                table.addCell(seance.getDuree() != null ? seance.getDuree() + " min" : "-");

                // Intensité
                table.addCell(seance.getIntensite() != null ? seance.getIntensite() + "%" : "-");

                // Type
                table.addCell(seance.getTypeSeance() != null && !seance.getTypeSeance().isEmpty() ? seance.getTypeSeance() : "-");

                // Exercices
                String exercices = seance.getExercices() != null && !seance.getExercices().isEmpty()
                        ? String.join(", ", seance.getExercices()) : "-";
                table.addCell(exercices);

                // Statut (seulement Terminée ou À venir)
                String statut;
                Boolean completed = seance.getCompleted();
                if (completed != null && completed) {
                    statut = "✓ Terminée";
                    completedCount++;
                } else {
                    statut = "○ À venir";
                    notStartedCount++;
                }

                Cell statutCell = new Cell().add(new Paragraph(statut));
                // Colorer le statut selon sa valeur
                if (statut.contains("Terminée")) {
                    statutCell.setBackgroundColor(new DeviceRgb(200, 230, 200)); // Vert clair
                } else {
                    statutCell.setBackgroundColor(new DeviceRgb(255, 235, 200)); // Orange clair
                }
                table.addCell(statutCell);
            }

            document.add(table);
            document.add(new Paragraph("\n"));

            // Légende des statuts
            document.add(new Paragraph("Légende:")
                    .setFontSize(12)
                    .setBold());
            document.add(new Paragraph("✓ Terminée - Séance déjà effectuée"));
            document.add(new Paragraph("○ À venir - Séance planifiée"));
            document.add(new Paragraph("\n"));

            // Récapitulatif avec les statistiques des statuts
            document.add(new Paragraph("Récapitulatif:")
                    .setFontSize(12)
                    .setBold());
            document.add(new Paragraph("Total des séances: " + seances.size()));
            document.add(new Paragraph("✓ Séances terminées: " + completedCount));
            document.add(new Paragraph("○ Séances à venir: " + notStartedCount));

            // Calculer le taux de complétion
            if (seances.size() > 0) {
                double completionRate = (completedCount * 100.0) / seances.size();
                document.add(new Paragraph("Taux de complétion: " + String.format("%.1f", completionRate) + "%"));
            }

            // Intensité moyenne
            if (seances.size() > 0) {
                double avgIntensity = seances.stream()
                        .filter(s -> s.getIntensite() != null)
                        .mapToInt(SeanceEntrainement::getIntensite)
                        .average()
                        .orElse(0);
                document.add(new Paragraph("Intensité moyenne: " + Math.round(avgIntensity) + "%"));
            }

            document.close();

        } catch (Exception e) {
            System.err.println("Error generating PDF: " + e.getMessage());
            e.printStackTrace();
            throw new Exception("Erreur lors de la génération du PDF: " + e.getMessage());
        }

        return baos.toByteArray();
    }

    /**
     * Envoyer l'email avec le PDF en pièce jointe
     */
    private void sendEmailWithPDF(String toEmail, String athleteName, byte[] pdfBytes, String coachName) throws Exception {
        if (toEmail == null || toEmail.isEmpty()) {
            throw new Exception("L'email de l'athlète n'est pas disponible");
        }

        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

        helper.setFrom(fromEmail);
        helper.setTo(toEmail);
        helper.setSubject("📋 Votre planning d'entraînement - R-Performance");

        // Contenu HTML professionnel
        String htmlContent = getEmailTemplate(athleteName, coachName);
        helper.setText(htmlContent, true);

        // Ajouter le PDF en pièce jointe
        String safeFileName = athleteName.replaceAll("\\s+", "_").replaceAll("[^a-zA-Z0-9_]", "");
        ByteArrayResource pdfResource = new ByteArrayResource(pdfBytes);
        helper.addAttachment("planning_entrainement_" + safeFileName + ".pdf", pdfResource);

        mailSender.send(message);
    }

    /**
     * Template HTML pour l'email
     */
    private String getEmailTemplate(String athleteName, String coachName) {
        String safeAthleteName = athleteName != null ? athleteName : "Athlète";
        String safeCoachName = coachName != null ? coachName : "votre coach";

        return "<!DOCTYPE html>\n" +
                "<html>\n" +
                "<head>\n" +
                "    <meta charset=\"UTF-8\">\n" +
                "    <style>\n" +
                "        body {\n" +
                "            font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif;\n" +
                "            margin: 0;\n" +
                "            padding: 0;\n" +
                "            background-color: #f4f4f4;\n" +
                "        }\n" +
                "        .container {\n" +
                "            max-width: 600px;\n" +
                "            margin: 20px auto;\n" +
                "            background: white;\n" +
                "            border-radius: 12px;\n" +
                "            overflow: hidden;\n" +
                "            box-shadow: 0 4px 15px rgba(0,0,0,0.1);\n" +
                "        }\n" +
                "        .header {\n" +
                "            background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);\n" +
                "            color: white;\n" +
                "            padding: 30px;\n" +
                "            text-align: center;\n" +
                "        }\n" +
                "        .header h1 {\n" +
                "            margin: 0;\n" +
                "            font-size: 24px;\n" +
                "        }\n" +
                "        .content {\n" +
                "            padding: 30px;\n" +
                "            line-height: 1.6;\n" +
                "            color: #333;\n" +
                "        }\n" +
                "        .info-box {\n" +
                "            background: #f8f9fa;\n" +
                "            border-left: 4px solid #667eea;\n" +
                "            padding: 15px;\n" +
                "            margin: 20px 0;\n" +
                "            border-radius: 8px;\n" +
                "        }\n" +
                "        .footer {\n" +
                "            background: #f8f9fa;\n" +
                "            padding: 20px;\n" +
                "            text-align: center;\n" +
                "            font-size: 12px;\n" +
                "            color: #666;\n" +
                "            border-top: 1px solid #eee;\n" +
                "        }\n" +
                "        .badge {\n" +
                "            display: inline-block;\n" +
                "            background: #e3f2fd;\n" +
                "            color: #1976d2;\n" +
                "            padding: 4px 12px;\n" +
                "            border-radius: 20px;\n" +
                "            font-size: 12px;\n" +
                "            margin: 5px 0;\n" +
                "        }\n" +
                "        ul {\n" +
                "            margin: 10px 0;\n" +
                "            padding-left: 20px;\n" +
                "        }\n" +
                "        li {\n" +
                "            margin: 5px 0;\n" +
                "        }\n" +
                "    </style>\n" +
                "</head>\n" +
                "<body>\n" +
                "    <div class=\"container\">\n" +
                "        <div class=\"header\">\n" +
                "            <h1>🏃 R-Performance</h1>\n" +
                "            <p>Votre planning d'entraînement</p>\n" +
                "        </div>\n" +
                "        <div class=\"content\">\n" +
                "            <h2>Bonjour " + safeAthleteName + " !</h2>\n" +
                "            <p>Votre coach <strong>" + safeCoachName + "</strong> vous a préparé un planning d'entraînement personnalisé.</p>\n" +
                "            \n" +
                "            <div class=\"info-box\">\n" +
                "                <strong>📎 Pièce jointe</strong><br>\n" +
                "                Vous trouverez ci-joint un document PDF contenant le détail de vos séances avec :\n" +
                "                <ul>\n" +
                "                    <li>Les dates et horaires des séances</li>\n" +
                "                    <li>La durée et l'intensité recommandées</li>\n" +
                "                    <li>Les exercices à réaliser</li>\n" +
                "                    <li>Le statut de chaque séance (Terminée / À venir)</li>\n" +
                "                    <li>Un récapitulatif complet de votre progression</li>\n" +
                "                </ul>\n" +
                "            </div>\n" +
                "            \n" +
                "            <p style=\"text-align: center;\">\n" +
                "                <span class=\"badge\">💪 Bon entraînement !</span>\n" +
                "            </p>\n" +
                "            \n" +
                "            <p>Restez motivé et n'hésitez pas à consulter régulièrement votre planning.</p>\n" +
                "            \n" +
                "            <hr style=\"margin: 20px 0;\">\n" +
                "            \n" +
                "            <p style=\"font-size: 14px; color: #666;\">\n" +
                "                <strong>💡 Conseil :</strong> N'oubliez pas de marquer vos séances comme terminées pour suivre votre progression !\n" +
                "            </p>\n" +
                "        </div>\n" +
                "        <div class=\"footer\">\n" +
                "            <p>Cet email a été envoyé automatiquement depuis la plateforme R-Performance.</p>\n" +
                "            <p>© 2025 R-Performance - Tous droits réservés</p>\n" +
                "        </div>\n" +
                "    </div>\n" +
                "</body>\n" +
                "</html>";
    }
}