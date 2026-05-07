package com.example.SpringBoot.entities;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.DBRef;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Date;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "rapports")
public class Rapport {

    @Id
    private String idRapport;

    @DBRef
    private Athlete athlete;

    @DBRef
    private Dashboard dashboard;

    private Date dateGeneration;
    private String typeRapport; // "PDF", "WORD", "HTML"
    private String titre;
    private String contenu; // Pour stocker le contenu généré
    private String cheminFichier; // Chemin où le fichier est sauvegardé

    // Données consolidées
    private Map<String, Object> resumeAthlete;
    private List<Map<String, Object>> dernieresMesures;
    private List<Map<String, Object>> dernieresPerformances;
    private List<Map<String, Object>> conseilsActifs;
    private Map<String, Object> statistiquesGlobales;

    // Graphiques générés (stockés au format byte[])
    private Map<String, Object> graphiques;

    private Date dateDebut;
    private Date dateFin;
    private String saison;

    // ========== CONSTRUCTEURS PERSONNALISÉS ==========

    public Rapport(Athlete athlete, Dashboard dashboard, Date dateGeneration,
                   String typeRapport, String titre, Date dateDebut, Date dateFin) {
        this.athlete = athlete;
        this.dashboard = dashboard;
        this.dateGeneration = dateGeneration;
        this.typeRapport = typeRapport;
        this.titre = titre;
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
    }

    // ========== MÉTHODES UTILITAIRES ==========

    /**
     * Vérifie si le rapport contient des graphiques
     */
    public boolean hasGraphiques() {
        return graphiques != null && !graphiques.isEmpty();
    }

    /**
     * Récupère un graphique spécifique par sa clé
     */
    public byte[] getGraphique(String key) {
        if (graphiques != null && graphiques.containsKey(key)) {
            Object value = graphiques.get(key);
            if (value instanceof byte[]) {
                return (byte[]) value;
            }
        }
        return null;
    }

    /**
     * Ajoute un graphique au rapport
     */
    public void addGraphique(String key, byte[] graphiqueData) {
        if (this.graphiques == null) {
            this.graphiques = new java.util.HashMap<>();
        }
        this.graphiques.put(key, graphiqueData);
    }

    /**
     * Supprime un graphique du rapport
     */
    public void removeGraphique(String key) {
        if (this.graphiques != null) {
            this.graphiques.remove(key);
        }
    }

    /**
     * Récupère le nombre de mesures
     */
    public int getNombreMesures() {
        if (statistiquesGlobales != null && statistiquesGlobales.containsKey("nombreMesures")) {
            Object value = statistiquesGlobales.get("nombreMesures");
            return value instanceof Number ? ((Number) value).intValue() : 0;
        }
        return 0;
    }

    /**
     * Récupère le nombre de performances
     */
    public int getNombrePerformances() {
        if (statistiquesGlobales != null && statistiquesGlobales.containsKey("nombrePerformances")) {
            Object value = statistiquesGlobales.get("nombrePerformances");
            return value instanceof Number ? ((Number) value).intValue() : 0;
        }
        return 0;
    }

    /**
     * Récupère le nombre de conseils
     */
    public int getNombreConseils() {
        if (statistiquesGlobales != null && statistiquesGlobales.containsKey("nombreConseils")) {
            Object value = statistiquesGlobales.get("nombreConseils");
            return value instanceof Number ? ((Number) value).intValue() : 0;
        }
        if (conseilsActifs != null) {
            return conseilsActifs.size();
        }
        return 0;
    }

    /**
     * Récupère le poids moyen
     */
    public Double getPoidsMoyen() {
        if (statistiquesGlobales != null && statistiquesGlobales.containsKey("poidsMoyen")) {
            Object value = statistiquesGlobales.get("poidsMoyen");
            return value instanceof Number ? ((Number) value).doubleValue() : 0.0;
        }
        return 0.0;
    }

    /**
     * Récupère l'IMC moyen
     */
    public Double getImcMoyen() {
        if (statistiquesGlobales != null && statistiquesGlobales.containsKey("imcMoyen")) {
            Object value = statistiquesGlobales.get("imcMoyen");
            return value instanceof Number ? ((Number) value).doubleValue() : 0.0;
        }
        return 0.0;
    }

    /**
     * Récupère le pourcentage de masse grasse moyen
     */
    public Double getMgMoyen() {
        if (statistiquesGlobales != null && statistiquesGlobales.containsKey("mgMoyen")) {
            Object value = statistiquesGlobales.get("mgMoyen");
            return value instanceof Number ? ((Number) value).doubleValue() : 0.0;
        }
        return 0.0;
    }

    /**
     * Récupère la VMA moyenne
     */
    public Double getVmaMoyenne() {
        if (statistiquesGlobales != null && statistiquesGlobales.containsKey("vmaMoyenne")) {
            Object value = statistiquesGlobales.get("vmaMoyenne");
            return value instanceof Number ? ((Number) value).doubleValue() : 0.0;
        }
        return 0.0;
    }

    /**
     * Récupère le VO2max moyen
     */
    public Double getVo2maxMoyen() {
        if (statistiquesGlobales != null && statistiquesGlobales.containsKey("vo2maxMoyen")) {
            Object value = statistiquesGlobales.get("vo2maxMoyen");
            return value instanceof Number ? ((Number) value).doubleValue() : 0.0;
        }
        return 0.0;
    }

    /**
     * Récupère la progression du poids
     */
    public Double getProgressionPoids() {
        if (statistiquesGlobales != null && statistiquesGlobales.containsKey("progressionPoids")) {
            Object value = statistiquesGlobales.get("progressionPoids");
            return value instanceof Number ? ((Number) value).doubleValue() : 0.0;
        }
        return 0.0;
    }

    /**
     * Récupère la progression de l'IMC
     */
    public Double getProgressionIMC() {
        if (statistiquesGlobales != null && statistiquesGlobales.containsKey("progressionIMC")) {
            Object value = statistiquesGlobales.get("progressionIMC");
            return value instanceof Number ? ((Number) value).doubleValue() : 0.0;
        }
        return 0.0;
    }

    /**
     * Récupère le résumé de l'athlète sous forme de texte formaté
     */
    public String getResumeAthleteTexte() {
        StringBuilder sb = new StringBuilder();
        if (resumeAthlete != null) {
            sb.append("Nom: ").append(resumeAthlete.getOrDefault("nom", "N/A")).append("\n");
            sb.append("Licence: ").append(resumeAthlete.getOrDefault("licence", "N/A")).append("\n");
            sb.append("Âge: ").append(resumeAthlete.getOrDefault("age", "N/A")).append(" ans\n");
            sb.append("Poste: ").append(resumeAthlete.getOrDefault("poste", "N/A")).append("\n");
            sb.append("Catégorie: ").append(resumeAthlete.getOrDefault("categorie", "N/A")).append("\n");
            sb.append("Saison: ").append(resumeAthlete.getOrDefault("saison", "N/A"));
        }
        return sb.toString();
    }

    /**
     * Récupère la période sous forme de texte
     */
    public String getPeriodeTexte() {
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("dd/MM/yyyy");
        return "du " + sdf.format(dateDebut) + " au " + sdf.format(dateFin);
    }

    @Override
    public String toString() {
        return "Rapport{" +
                "idRapport='" + idRapport + '\'' +
                ", titre='" + titre + '\'' +
                ", dateGeneration=" + dateGeneration +
                ", typeRapport='" + typeRapport + '\'' +
                ", athlete=" + (athlete != null ? athlete.getNomComplet() : "null") +
                ", dateDebut=" + dateDebut +
                ", dateFin=" + dateFin +
                ", saison='" + saison + '\'' +
                ", nombreMesures=" + getNombreMesures() +
                ", nombrePerformances=" + getNombrePerformances() +
                ", nombreConseils=" + getNombreConseils() +
                ", aGraphiques=" + hasGraphiques() +
                '}';
    }
}