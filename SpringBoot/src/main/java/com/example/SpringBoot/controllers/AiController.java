package com.example.SpringBoot.controllers;

import com.example.SpringBoot.entities.*;
import com.example.SpringBoot.payload.response.AthleteDTO;
import com.example.SpringBoot.repositories.AthleteRepo;
import com.example.SpringBoot.repositories.CoachRepo;
import com.example.SpringBoot.services.*;
import com.example.SpringBoot.serviceImplement.ConseilImplement;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.text.SimpleDateFormat;
import java.util.*;

@RestController
@RequestMapping("/ai")
public class AiController {

    private static final Logger logger = LoggerFactory.getLogger(AiController.class);

    @Autowired
    private AthleteRepo athleteRepo;

    @Autowired
    private CoachRepo coachRepo;

    @Autowired
    private DashboardInterface dashboardService;

    @Autowired
    private MesureTemporelleInterface mesureService;

    @Autowired
    private PerformanceInterface performanceService;

    @Autowired
    private ConseilImplement conseilService;

    @Value("${ai.service.url:http://localhost:5000}")
    private String aiServiceUrl;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");

    @PostMapping("/analyze")
    public ResponseEntity<?> analyzeFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "saison", required = false, defaultValue = "2025/2026") String saison,
            @RequestParam("coachId") String coachId) {

        logger.info("========== DÉBUT ANALYSE FICHIER ==========");
        logger.info("Fichier reçu: {}", file.getOriginalFilename());
        logger.info("Saison: {}", saison);
        logger.info("Coach ID: {}", coachId);

        try {
            // 1. Récupérer la spécialité du coach depuis la base de données
            Coach coach = coachRepo.findById(coachId).orElse(null);
            String sportSpecialite = "football"; // default

            if (coach != null && coach.getSpecialiteCoach() != null) {
                sportSpecialite = coach.getSpecialiteCoach().toLowerCase();
                logger.info("✅ Spécialité du coach détectée: {}", sportSpecialite);
            } else {
                logger.warn("⚠️ Coach non trouvé (ID: {}) ou spécialité null, utilisation de 'football' par défaut", coachId);
            }

            // 2. Envoyer le fichier au service Python
            RestTemplate restTemplate = new RestTemplate();

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);

            org.springframework.core.io.ByteArrayResource resource =
                    new org.springframework.core.io.ByteArrayResource(file.getBytes()) {
                        @Override
                        public String getFilename() {
                            return file.getOriginalFilename();
                        }
                    };

            org.springframework.util.LinkedMultiValueMap<String, Object> body =
                    new org.springframework.util.LinkedMultiValueMap<>();
            body.add("file", resource);
            body.add("saison", saison);
            body.add("specialite", sportSpecialite);

            HttpEntity<org.springframework.util.LinkedMultiValueMap<String, Object>> requestEntity =
                    new HttpEntity<>(body, headers);

            logger.info("Envoi au service Python: {} avec spécialité {}", aiServiceUrl + "/analyze", sportSpecialite);
            ResponseEntity<String> response = restTemplate.exchange(
                    aiServiceUrl + "/analyze",
                    HttpMethod.POST,
                    requestEntity,
                    String.class
            );

            logger.info("Réponse IA reçue - Status: {}", response.getStatusCode());

            JsonNode root = objectMapper.readTree(response.getBody());

            if (!root.has("athletes")) {
                logger.error("Réponse IA invalide - pas de champ 'athletes'");
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("error", "Format réponse IA invalide");
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
            }

            JsonNode athletes = root.get("athletes");
            JsonNode statistiques = root.has("statistiques") ? root.get("statistiques") : null;
            JsonNode graphiques = root.has("graphiques") ? root.get("graphiques") : null;

            logger.info("Athlètes trouvés: {}", athletes.size());

            // 3. Valider les licences avec la base de données
            List<Athlete> allAthletes = athleteRepo.findAll();
            Map<Integer, Athlete> athleteMap = new HashMap<>();

            for (Athlete a : allAthletes) {
                if (a != null && a.getCodeAthlete() > 0) {
                    athleteMap.put(a.getCodeAthlete(), a);
                    logger.debug("Athlète en base: {} - {}", a.getCodeAthlete(), a.getNomComplet());
                }
            }

            List<JsonNode> validAthletes = new ArrayList<>();
            Map<String, String> invalidLicences = new HashMap<>();

            for (JsonNode athlete : athletes) {
                if (!athlete.has("licence")) continue;

                String licenceStr = athlete.get("licence").asText();

                if (!licenceStr.matches("\\d+")) {
                    invalidLicences.put(licenceStr, "Format invalide");
                    continue;
                }

                int code = Integer.parseInt(licenceStr);
                Athlete found = athleteMap.get(code);

                if (found != null) {
                    validAthletes.add(athlete);
                    logger.info("✅ Athlète valide: {} - {}", code, found.getNomComplet());
                } else {
                    invalidLicences.put(licenceStr, "Licence non trouvée");
                    logger.warn("❌ Licence invalide: {}", code);
                }
            }

            if (validAthletes.isEmpty()) {
                Map<String, Object> emptyResponse = new HashMap<>();
                emptyResponse.put("success", false);
                emptyResponse.put("total", 0);
                emptyResponse.put("saved", new ArrayList<>());
                emptyResponse.put("invalid", invalidLicences);
                emptyResponse.put("message", "Aucun athlète valide trouvé");
                return ResponseEntity.ok(emptyResponse);
            }

            // 4. Sauvegarder les données et construire les DTOs
            List<AthleteDTO> savedAthletes = new ArrayList<>();

            for (JsonNode athleteNode : validAthletes) {
                int code = Integer.parseInt(athleteNode.get("licence").asText());
                Athlete athlete = athleteMap.get(code);

                if (athlete == null) {
                    logger.warn("Athlète null pour code: {}", code);
                    continue;
                }

                logger.info("Sauvegarde pour: {}", athlete.getNomComplet());

                // ========== DASHBOARD ==========
                Dashboard dashboard = null;
                try {
                    dashboard = dashboardService.getDashboardByAthleteId(athlete.getId());
                } catch (RuntimeException e) {
                    dashboard = new Dashboard();
                    dashboard.setAthlete(athlete);
                }

                dashboard.setLicence(String.valueOf(code));
                dashboard.setNomAthlete(athlete.getNomComplet());

                if (athleteNode.has("categorie")) {
                    dashboard.setCatégorie(athleteNode.get("categorie").asText());
                }
                if (athleteNode.has("poste")) {
                    dashboard.setPoste(athleteNode.get("poste").asText());
                }

                dashboard.setSaison(saison);

                if (athleteNode.has("age")) {
                    int age = athleteNode.get("age").asInt();
                    dashboard.setAge(age);
                    logger.info("📊 Dashboard mis à jour - Âge: {} pour {}", age, athlete.getNomComplet());
                }

                if (athleteNode.has("dateNaissance") && !athleteNode.get("dateNaissance").asText().isEmpty()) {
                    try {
                        Date birthDate = dateFormat.parse(athleteNode.get("dateNaissance").asText());
                        dashboard.setDateNaissance(birthDate);
                    } catch (Exception e) {
                        logger.warn("Erreur parsing date naissance: {}", e.getMessage());
                    }
                }

                dashboard = dashboardService.addDashboard(dashboard);
                logger.info("✅ Dashboard sauvegardé - ID: {}", dashboard.getIdDashboard());

                // ========== MESURE ==========
                if (athleteNode.has("mesure")) {
                    JsonNode mesureNode = athleteNode.get("mesure");
                    MesureTemporelle mesure = new MesureTemporelle();
                    mesure.setDashboard(dashboard);
                    mesure.setDateMesure(new Date());

                    if (mesureNode.has("typeMesure")) {
                        mesure.setTypeMesure(mesureNode.get("typeMesure").asText());
                    } else {
                        mesure.setTypeMesure("Anthropométrique");
                    }

                    if (mesureNode.has("poids")) {
                        mesure.setPoids(mesureNode.get("poids").asDouble());
                    }
                    if (mesureNode.has("taille")) {
                        mesure.setTaille(mesureNode.get("taille").asDouble());
                    }
                    if (mesureNode.has("imc")) {
                        mesure.setImc(mesureNode.get("imc").asDouble());
                    }
                    if (mesureNode.has("pourcentageMG")) {
                        mesure.setPourcentageMG(mesureNode.get("pourcentageMG").asDouble());
                    }

                    Map<String, Object> spec = new HashMap<>();
                    if (mesureNode.has("donneesSpecifiques")) {
                        JsonNode specNode = mesureNode.get("donneesSpecifiques");

                        // ========== CHAMPS EXISTANTS ==========
                        if (specNode.has("plis")) {
                            JsonNode plisNode = specNode.get("plis");
                            if (plisNode.isArray()) {
                                List<Integer> plisList = new ArrayList<>();
                                for (JsonNode p : plisNode) {
                                    plisList.add(p.asInt());
                                }
                                spec.put("plis", plisList);
                            } else {
                                spec.put("plis", specNode.get("plis").asText());
                            }
                        }

                        if (specNode.has("mensurations")) {
                            JsonNode mensNode = specNode.get("mensurations");
                            if (mensNode.isArray()) {
                                List<Integer> mensList = new ArrayList<>();
                                for (JsonNode m : mensNode) {
                                    mensList.add(m.asInt());
                                }
                                spec.put("mensurations", mensList);
                            } else {
                                spec.put("mensurations", mensNode.asText());
                            }
                        }

                        if (specNode.has("valeur_athlete")) {
                            spec.put("valeur_athlete", specNode.get("valeur_athlete").asDouble());
                            logger.info("✅ valeur_athlete ajoutée: {}", specNode.get("valeur_athlete").asDouble());
                        }

                        if (specNode.has("pourcentage_blessure")) {
                            spec.put("pourcentage_blessure", specNode.get("pourcentage_blessure").asDouble());
                            logger.info("✅ pourcentage_blessure ajoutée: {}", specNode.get("pourcentage_blessure").asDouble());
                        }

                        // ========== NOUVEAUX CHAMPS BASKETBALL ==========
                        // Pourcentages de shoot
                        if (specNode.has("field_goals_percentage")) {
                            spec.put("field_goals_percentage", specNode.get("field_goals_percentage").asDouble());
                            logger.info("🏀 field_goals_percentage: {}", specNode.get("field_goals_percentage").asDouble());
                        }
                        if (specNode.has("three_point_percentage")) {
                            spec.put("three_point_percentage", specNode.get("three_point_percentage").asDouble());
                            logger.info("🏀 three_point_percentage: {}", specNode.get("three_point_percentage").asDouble());
                        }
                        if (specNode.has("free_throw_percentage")) {
                            spec.put("free_throw_percentage", specNode.get("free_throw_percentage").asDouble());
                            logger.info("🏀 free_throw_percentage: {}", specNode.get("free_throw_percentage").asDouble());
                        }

                        // True Shooting & Effective FG
                        if (specNode.has("true_shooting_pct")) {
                            spec.put("true_shooting_pct", specNode.get("true_shooting_pct").asDouble());
                            logger.info("🏀 true_shooting_pct: {}", specNode.get("true_shooting_pct").asDouble());
                        }
                        if (specNode.has("effective_fg_pct")) {
                            spec.put("effective_fg_pct", specNode.get("effective_fg_pct").asDouble());
                            logger.info("🏀 effective_fg_pct: {}", specNode.get("effective_fg_pct").asDouble());
                        }

                        // Rebonds
                        if (specNode.has("rebound_ratio")) {
                            spec.put("rebound_ratio", specNode.get("rebound_ratio").asDouble());
                            logger.info("🏀 rebound_ratio: {}", specNode.get("rebound_ratio").asDouble());
                        }
                        if (specNode.has("offensive_rebound_pct")) {
                            spec.put("offensive_rebound_pct", specNode.get("offensive_rebound_pct").asDouble());
                        }
                        if (specNode.has("defensive_rebound_pct")) {
                            spec.put("defensive_rebound_pct", specNode.get("defensive_rebound_pct").asDouble());
                        }

                        // Ratio
                        if (specNode.has("assist_turnover_ratio")) {
                            spec.put("assist_turnover_ratio", specNode.get("assist_turnover_ratio").asDouble());
                            logger.info("🏀 assist_turnover_ratio: {}", specNode.get("assist_turnover_ratio").asDouble());
                        }

                        // Statistiques par match
                        if (specNode.has("steals_per_game")) {
                            spec.put("steals_per_game", specNode.get("steals_per_game").asDouble());
                        }
                        if (specNode.has("blocks_per_game")) {
                            spec.put("blocks_per_game", specNode.get("blocks_per_game").asDouble());
                        }
                        if (specNode.has("turnovers_per_game")) {
                            spec.put("turnovers_per_game", specNode.get("turnovers_per_game").asDouble());
                        }
                        if (specNode.has("fouls_per_game")) {
                            spec.put("fouls_per_game", specNode.get("fouls_per_game").asDouble());
                        }

                        // Scores avancés
                        if (specNode.has("game_score")) {
                            spec.put("game_score", specNode.get("game_score").asDouble());
                            logger.info("🏀 game_score: {}", specNode.get("game_score").asDouble());
                        }
                        if (specNode.has("per")) {
                            spec.put("per", specNode.get("per").asDouble());
                            logger.info("🏀 per: {}", specNode.get("per").asDouble());
                        }
                        if (specNode.has("minutes_normalisees")) {
                            spec.put("minutes_normalisees", specNode.get("minutes_normalisees").asDouble());
                        }
                        if (specNode.has("points_per_possession")) {
                            spec.put("points_per_possession", specNode.get("points_per_possession").asDouble());
                        }
                        if (specNode.has("versatility_score")) {
                            spec.put("versatility_score", specNode.get("versatility_score").asDouble());
                            logger.info("🏀 versatility_score: {}", specNode.get("versatility_score").asDouble());
                        }
                        if (specNode.has("performance_level")) {
                            spec.put("performance_level", specNode.get("performance_level").asText());
                            logger.info("🏀 performance_level: {}", specNode.get("performance_level").asText());
                        }
                        if (specNode.has("defensive_efficiency")) {
                            spec.put("defensive_efficiency", specNode.get("defensive_efficiency").asDouble());
                        }
                        if (specNode.has("added_value")) {
                            spec.put("added_value", specNode.get("added_value").asDouble());
                        }
                        if (specNode.has("usage_rate")) {
                            spec.put("usage_rate", specNode.get("usage_rate").asDouble());
                            logger.info("🏀 usage_rate: {}", specNode.get("usage_rate").asDouble());
                        }

                        // Statistiques avancées
                        if (specNode.has("double_double")) {
                            spec.put("double_double", specNode.get("double_double").asInt());
                        }
                        if (specNode.has("triple_double")) {
                            spec.put("triple_double", specNode.get("triple_double").asInt());
                        }
                        if (specNode.has("efficiency_rating")) {
                            spec.put("efficiency_rating", specNode.get("efficiency_rating").asDouble());
                            logger.info("🏀 efficiency_rating: {}", specNode.get("efficiency_rating").asDouble());
                        }
                        if (specNode.has("plus_minus")) {
                            spec.put("plus_minus", specNode.get("plus_minus").asDouble());
                        }
                        if (specNode.has("win_shares")) {
                            spec.put("win_shares", specNode.get("win_shares").asDouble());
                        }
                        if (specNode.has("box_plus_minus")) {
                            spec.put("box_plus_minus", specNode.get("box_plus_minus").asDouble());
                        }
                        if (specNode.has("value_over_replacement")) {
                            spec.put("value_over_replacement", specNode.get("value_over_replacement").asDouble());
                        }

                        // Scores de performance
                        if (specNode.has("true_hustle_score")) {
                            spec.put("true_hustle_score", specNode.get("true_hustle_score").asDouble());
                        }
                        if (specNode.has("clutch_performance")) {
                            spec.put("clutch_performance", specNode.get("clutch_performance").asDouble());
                        }
                        if (specNode.has("consistency_score")) {
                            spec.put("consistency_score", specNode.get("consistency_score").asDouble());
                            logger.info("🏀 consistency_score: {}", specNode.get("consistency_score").asDouble());
                        }
                        if (specNode.has("durability_score")) {
                            spec.put("durability_score", specNode.get("durability_score").asDouble());
                        }
                        if (specNode.has("leadership_index")) {
                            spec.put("leadership_index", specNode.get("leadership_index").asDouble());
                        }
                        if (specNode.has("experience_level")) {
                            spec.put("experience_level", specNode.get("experience_level").asText());
                            logger.info("🏀 experience_level: {}", specNode.get("experience_level").asText());
                        }
                        if (specNode.has("role_efficiency")) {
                            spec.put("role_efficiency", specNode.get("role_efficiency").asDouble());
                        }
                    }

                    mesure.setDonneesSpecifiques(spec);
                    mesureService.addMesure(mesure);
                    logger.info("✅ Mesure sauvegardée pour {} avec {} métriques",
                            athlete.getNomComplet(), spec.size());
                }

                // ========== PERFORMANCE ==========
                if (athleteNode.has("performance")) {
                    JsonNode perfNode = athleteNode.get("performance");
                    Performance perf = new Performance();
                    perf.setDashboard(dashboard);
                    perf.setDate(new Date());

                    if (perfNode.has("vitesse")) {
                        perf.setVitesse(perfNode.get("vitesse").asDouble());
                    }
                    if (perfNode.has("endurance")) {
                        perf.setEndurance(perfNode.get("endurance").asDouble());
                    }
                    if (perfNode.has("force")) {
                        perf.setForce(perfNode.get("force").asDouble());
                    }

                    // CRÉER UNE NOUVELLE MAP POUR LES INDICATEURS
                    Map<String, Double> indicateurs = new HashMap<>();

                    if (perfNode.has("indicateursSpecifiques")) {
                        JsonNode spec = perfNode.get("indicateursSpecifiques");

                        // Récupérer TOUS les champs de indicateursSpecifiques
                        Iterator<String> fieldNames = spec.fieldNames();
                        while (fieldNames.hasNext()) {
                            String fieldName = fieldNames.next();
                            JsonNode fieldValue = spec.get(fieldName);
                            if (fieldValue.isNumber()) {
                                indicateurs.put(fieldName, fieldValue.asDouble());
                                logger.info("📊 Ajout indicateur: {} = {}", fieldName, fieldValue.asDouble());
                            } else if (fieldValue.isTextual()) {
                                logger.info("📝 Champ texte ignoré: {} = {}", fieldName, fieldValue.asText());
                            }
                        }
                    }

                    // Vérifier que nous avons bien des indicateurs
                    if (indicateurs.isEmpty()) {
                        logger.warn("⚠️ Aucun indicateur trouvé pour {}", athlete.getNomComplet());
                    } else {
                        logger.info("📊 Total indicateurs pour {}: {}", athlete.getNomComplet(), indicateurs.size());
                        for (Map.Entry<String, Double> entry : indicateurs.entrySet()) {
                            logger.info("   - {}: {}", entry.getKey(), entry.getValue());
                        }
                    }

                    perf.setIndicateursSpecifiques(indicateurs);

                    Performance savedPerf = performanceService.addPerformance(perf);
                    logger.info("✅ Performance sauvegardée pour {} avec ID: {}", athlete.getNomComplet(), savedPerf.getIdPerformance());

                    // Vérifier après sauvegarde
                    if (savedPerf.getIndicateursSpecifiques() != null) {
                        logger.info("✅ Indicateurs après sauvegarde: {}", savedPerf.getIndicateursSpecifiques().keySet());
                    }
                }

                // ========== CONSEILS (avec date) ==========
                if (athleteNode.has("conseils")) {
                    Date currentDate = new Date();
                    for (JsonNode conseilNode : athleteNode.get("conseils")) {
                        Conseil conseil = new Conseil();
                        conseil.setAthlete(athlete);
                        List<String> list = new ArrayList<>();
                        list.add(conseilNode.has("categorie") ? conseilNode.get("categorie").asText() : "Général");
                        list.add(conseilNode.has("conseil") ? conseilNode.get("conseil").asText() : "");
                        list.add(conseilNode.has("priorite") ? conseilNode.get("priorite").asText() : "Moyenne");
                        conseil.setList(list);
                        conseil.setDateConseil(currentDate);
                        conseilService.addConseil(conseil);
                        logger.info("✅ Conseil sauvegardé pour {} avec date {}", athlete.getNomComplet(), currentDate);
                    }
                }

                // Créer le DTO pour l'athlète sauvegardé
                AthleteDTO savedAthleteDTO = new AthleteDTO();
                savedAthleteDTO.setId(athlete.getId());
                savedAthleteDTO.setNomComplet(athlete.getNomComplet());
                savedAthleteDTO.setSpecialiteAthlete(athlete.getSpecialiteAthlete());
                savedAthleteDTO.setCodeAthlete(athlete.getCodeAthlete());
                savedAthleteDTO.setCoachId(athlete.getCoachId());

                savedAthletes.add(savedAthleteDTO);
            }

            // 5. Construire la réponse finale avec les DTOs
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("total", savedAthletes.size());
            result.put("saved", savedAthletes);
            result.put("invalid", invalidLicences);

            if (statistiques != null) {
                result.put("statistiques", statistiques);
            }

            if (graphiques != null) {
                result.put("graphiques", graphiques);
            }

            logger.info("========== ANALYSE TERMINÉE ==========");
            logger.info("Sauvegardés: {}, Invalides: {}", savedAthletes.size(), invalidLicences.size());

            return ResponseEntity.ok(result);

        } catch (Exception e) {
            logger.error("ERREUR: {}", e.getMessage(), e);
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage() != null ? e.getMessage() : "Erreur inconnue");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }
}