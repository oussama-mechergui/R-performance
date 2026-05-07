import numpy as np
import pandas as pd
from sklearn.neighbors import NearestNeighbors
from sklearn.preprocessing import StandardScaler
import joblib
import os
import json

class RecommenderModel:
    """Système de recommandation avancé avec ML et base de connaissances"""
    
    def __init__(self):
        self.knn_model = None
        self.recommendation_db = self._load_recommendation_db()
        self.scaler = StandardScaler()
        self._load_knn_model()
    
    def _load_recommendation_db(self):
        """Charge la base de connaissances des recommandations"""
        return {
            'football': {
                'technical': {
                    'gardien': [
                        "Travail spécifique des réflexes: 30 min/jour avec balles",
                        "Exercices de pliométrie pour l'explosivité: 3x/semaine",
                        "Analyse vidéo des placements: 2 séances/semaine"
                    ],
                    'defenseur': [
                        "Travail des duels aériens: 20 répétitions par séance",
                        "Exercices de placement et anticipation",
                        "Renforcement musculaire des ischio-jambiers: 2x/semaine"
                    ],
                    'milieu': [
                        "Fractionné long 2x/semaine à 90% VMA",
                        "Travail de la vision du jeu: 30 min/séance",
                        "Passes sous pression: 100 répétitions"
                    ],
                    'attaquant': [
                        "Finition: 50 ballons/séance (30% pied faible)",
                        "Accélérations sur 10-20m avec changement de direction",
                        "Travail de protection de balle dos au but"
                    ]
                },
                'physical': {
                    'imc_low': "Programme de prise de masse: +500 kcal/jour, 3 séances musculation/semaine",
                    'imc_high': "Déficit calorique modéré: -300 kcal/jour, HIIT 3x/semaine",
                    'mg_low': "Augmenter protéines (2g/kg), ajouter bonnes graisses (avocat, oléagineux)",
                    'mg_high': "HIIT 3x/semaine, réduction glucides rapides, augmentation protéines",
                    'vma_low': "Fractionné court 30/30 à 105% VMA, 2x/semaine",
                    'vo2max_low': "Sorties longues 45-60 min à 70% FCmax, 2x/semaine"
                }
            },
            'natation': {
                'technical': {
                    'crawl': [
                        "Travail de la longueur de coulée: 25m en moins de 15 cycles",
                        "Exercices avec pull-buoy pour améliorer la flottaison",
                        "Travail de la respiration: 3-5-7 mouvements par inspiration"
                    ],
                    'brassee': [
                        "Travail de la coordination bras-jambes",
                        "Exercices de souplesse des chevilles",
                        "Amélioration du temps de glisse après battements"
                    ],
                    'papillon': [
                        "Renforcement du dos et des épaules",
                        "Travail du rythme ondulatoire",
                        "Exercices avec palmes pour sensation de vagues"
                    ],
                    'dos': [
                        "Travail de rotation des épaules",
                        "Exercices de vision du plafond pour alignement",
                        "Amélioration du battement de jambes"
                    ]
                },
                'physical': {
                    'imc_low': "Renforcement musculaire avec poids, augmentation calories",
                    'imc_high': "Réduction masse grasse pour meilleure flottabilité",
                    'vo2max_low': "Fractionné en eau libre: 10x100m à 90%",
                    'volume_low': "Augmenter progressivement volume: +2km/semaine"
                }
            },
            'basketball': {
                'technical': {
                    'meneur': [
                        "Dribble sous pression: 30 min/jour",
                        "Travail de passes: 200 passes/séance",
                        "Lecture du jeu: analyse vidéo des systèmes"
                    ],
                    'arriere': [
                        "Shoot: 200 tirs par séance (100% catch and shoot)",
                        "Défense: travail de placement et anticipation",
                        "Création de son propre shoot: 1 contre 1"
                    ],
                    'ailier': [
                        "Travail du poste bas: 100 tirs en pivot",
                        "Rebond offensif: lecture des trajectoires",
                        "Shoot extérieur: 150 tirs à 3 points"
                    ],
                    'pivot': [
                        "Travail des appuis dans la raquette",
                        "Renforcement du haut du corps",
                        "Shoot en déséquilibre après contact"
                    ]
                },
                'physical': {
                    'imc_low': "Prise de masse musculaire, augmentation protéines",
                    'imc_high': "Perte de poids pour meilleure mobilité",
                    'per_low': "Travail de finition, amélioration du pourcentage de shoot",
                    'points_low': "Travail du shoot extérieur, lecture du jeu"
                }
            }
        }
    
    def _load_knn_model(self):
        """Charge ou entraîne un modèle KNN pour recommandations personnalisées"""
        model_path = os.path.join(os.path.dirname(__file__), 'models', 'recommender_knn.pkl')
        try:
            if os.path.exists(model_path):
                self.knn_model = joblib.load(model_path)
        except:
            self.knn_model = None
    
    def generate_pro_recommendations(self, athlete_data, analysis):
        """Génère des recommandations professionnelles personnalisées avec ML"""
        recommendations = []
        
        poste = athlete_data.get("poste", "")
        sport = athlete_data.get("sport", "football")
        imc = analysis.get("imc", 0)
        mg = analysis.get("pourcentage_mg", 0)
        vo2max = analysis.get("vo2max", 0)
        vma = analysis.get("vma", 0)
        age = athlete_data.get("age", 25)
        
        sport_db = self.recommendation_db.get(sport, self.recommendation_db['football'])
        
        # 1. Recommandations techniques par poste (plus intelligentes)
        tech_recs = self._get_technical_recommendations(poste, sport, athlete_data)
        recommendations.extend(tech_recs)
        
        # 2. Recommandations physiques avec priorisation
        phys_recs = self._get_physical_recommendations(imc, mg, vma, vo2max, age, sport)
        recommendations.extend(phys_recs)
        
        # 3. Recommandations ML (si modèle disponible)
        if self.knn_model:
            ml_recs = self._get_ml_recommendations(athlete_data, analysis)
            recommendations.extend(ml_recs)
        
        # 4. Recommandations de récupération et prévention
        recovery_recs = self._get_recovery_recommendations(age, sport, athlete_data)
        recommendations.extend(recovery_recs)
        
        # 5. Recommandations nutritionnelles avancées
        nutrition_recs = self._get_nutrition_recommendations(imc, mg, sport, athlete_data)
        recommendations.extend(nutrition_recs)
        
        # 6. Recommandations spécifiques selon le niveau
        level_recs = self._get_level_recommendations(athlete_data, sport)
        recommendations.extend(level_recs)
        
        # Déduplication et tri par priorité
        unique_recs = []
        seen = set()
        for rec in recommendations:
            key = f"{rec['categorie']}_{rec['conseil']}"
            if key not in seen:
                seen.add(key)
                unique_recs.append(rec)
        
        # Trier par priorité (Haute > Moyenne > Basse)
        priority_order = {'Haute': 0, 'Moyenne': 1, 'Basse': 2}
        unique_recs.sort(key=lambda x: priority_order.get(x.get('priorite', 'Moyenne'), 1))
        
        return unique_recs[:10]  # Max 10 recommandations
    
    def _get_technical_recommendations(self, poste, sport, athlete_data):
        """Recommandations techniques personnalisées"""
        recs = []
        sport_db = self.recommendation_db.get(sport, self.recommendation_db['football'])
        technical_db = sport_db.get('technical', {})
        
        # Trouver les recommandations correspondant au poste
        found = False
        for key in technical_db:
            if key.lower() in poste.lower():
                for conseil in technical_db[key][:2]:
                    recs.append({
                        "categorie": "Technique",
                        "conseil": conseil,
                        "priorite": "Haute"
                    })
                found = True
                break
        
        # Si pas de recommandations spécifiques, recommandations générales
        if not found and technical_db:
            first_key = list(technical_db.keys())[0]
            for conseil in technical_db[first_key][:1]:
                recs.append({
                    "categorie": "Technique",
                    "conseil": conseil,
                    "priorite": "Moyenne"
                })
        
        return recs
    
    def _get_physical_recommendations(self, imc, mg, vma, vo2max, age, sport):
        """Recommandations physiques avec analyse des seuils"""
        recs = []
        sport_db = self.recommendation_db.get(sport, self.recommendation_db['football'])
        physical_db = sport_db.get('physical', {})
        
        # Analyse IMC
        if imc > 0:
            if sport == 'football':
                if imc > 25:
                    recs.append({
                        "categorie": "Physique & Nutrition",
                        "conseil": physical_db.get('imc_high', "Programme de perte de poids personnalisé"),
                        "priorite": "Haute"
                    })
                elif imc < 18.5:
                    recs.append({
                        "categorie": "Physique & Nutrition",
                        "conseil": physical_db.get('imc_low', "Programme de prise de masse"),
                        "priorite": "Haute"
                    })
            elif sport == 'basketball':
                if imc > 27:
                    recs.append({
                        "categorie": "Physique",
                        "conseil": "Perte de poids pour améliorer mobilité. Déficit calorique de 300 kcal/jour.",
                        "priorite": "Haute"
                    })
                elif imc < 19:
                    recs.append({
                        "categorie": "Physique",
                        "conseil": "Prise de masse musculaire pour meilleur impact physique",
                        "priorite": "Haute"
                    })
        
        # Analyse %MG
        if mg > 0:
            if mg > (18 if sport == 'football' else 16 if sport == 'natation' else 14):
                recs.append({
                    "categorie": "Nutrition",
                    "conseil": physical_db.get('mg_high', f"Réduction masse grasse: {mg}% -> objectif {12 if sport == 'football' else 10}%"),
                    "priorite": "Haute"
                })
            elif mg < (8 if sport == 'football' else 9 if sport == 'natation' else 7):
                recs.append({
                    "categorie": "Nutrition",
                    "conseil": physical_db.get('mg_low', f"Augmentation masse musculaire: {mg}% -> objectif {12 if sport == 'football' else 11}%"),
                    "priorite": "Haute"
                })
        
        # Analyse VMA
        if vma > 0:
            if sport == 'football':
                if vma < 14:
                    recs.append({
                        "categorie": "Aérobie",
                        "conseil": physical_db.get('vma_low', f"VMA faible ({vma} km/h). Fractionné 30/30, 2x/semaine."),
                        "priorite": "Haute"
                    })
                elif vma > 18:
                    recs.append({
                        "categorie": "Aérobie",
                        "conseil": f"Excellent VMA ({vma} km/h). Maintenir avec 1 séance de fractionné/semaine.",
                        "priorite": "Basse"
                    })
        
        # Analyse VO2max
        if vo2max > 0:
            seuil_vo2 = {'football': 50, 'natation': 55, 'basketball': 48}
            if vo2max < seuil_vo2.get(sport, 50):
                recs.append({
                    "categorie": "Endurance",
                    "conseil": physical_db.get('vo2max_low', f"VO2max à améliorer ({vo2max}). Sorties longues 2x/semaine."),
                    "priorite": "Moyenne"
                })
        
        return recs
    
    def _get_ml_recommendations(self, athlete_data, analysis):
        """Recommandations basées sur ML (similarité avec athlètes de haut niveau)"""
        recs = []
        
        # Simuler des recommandations ML (en production, ça viendrait d'un vrai modèle)
        score_forme = analysis.get('forme_score', 50)
        alerte = analysis.get('alerte_score', 0)
        
        if score_forme < 40:
            recs.append({
                "categorie": "Performance",
                "conseil": "Score de forme faible. Consultation avec préparateur physique recommandée.",
                "priorite": "Haute"
            })
        elif score_forme > 80:
            recs.append({
                "categorie": "Performance",
                "conseil": "Excellent niveau de forme. Maintenir avec travail spécifique.",
                "priorite": "Basse"
            })
        
        if alerte > 70:
            recs.append({
                "categorie": "Prévention",
                "conseil": "Risque élevé de blessure. Réduction charge d'entraînement de 30% cette semaine.",
                "priorite": "Haute"
            })
        elif alerte > 40:
            recs.append({
                "categorie": "Prévention",
                "conseil": "Risque modéré. Ajouter 15 min d'étirements et prévention spécifique.",
                "priorite": "Moyenne"
            })
        
        return recs
    
    def _get_recovery_recommendations(self, age, sport, athlete_data):
        """Recommandations de récupération"""
        recs = [
            {
                "categorie": "Récupération",
                "conseil": "Sommeil: 8h minimum, coucher avant 23h.",
                "priorite": "Haute"
            },
            {
                "categorie": "Récupération",
                "conseil": "Hydratation: 2-3L/jour, boisson isotonique après effort.",
                "priorite": "Haute"
            }
        ]
        
        if age > 30:
            recs.append({
                "categorie": "Récupération",
                "conseil": "Séances de cryothérapie 1x/semaine pour athlète vétéran.",
                "priorite": "Moyenne"
            })
        
        if sport == 'natation':
            recs.append({
                "categorie": "Récupération",
                "conseil": "Bain d'eau froide après séance intensive (10 min à 15°C).",
                "priorite": "Moyenne"
            })
        elif sport == 'basketball':
            recs.append({
                "categorie": "Récupération",
                "conseil": "Compression et élévation des jambes post-match.",
                "priorite": "Moyenne"
            })
        
        return recs
    
    def _get_nutrition_recommendations(self, imc, mg, sport, athlete_data):
        """Recommandations nutritionnelles avancées"""
        recs = []
        age = athlete_data.get('age', 25)
        sexe = athlete_data.get('sexe', 'M')
        
        # Calcul des besoins caloriques de base
        if sexe == 'M':
            bmr = 66 + (13.7 * athlete_data.get('poids', 70)) + (5 * athlete_data.get('taille', 175) * 100) - (6.8 * age)
        else:
            bmr = 655 + (9.6 * athlete_data.get('poids', 60)) + (1.8 * athlete_data.get('taille', 165) * 100) - (4.7 * age)
        
        # Facteur d'activité
        activity_factors = {'football': 1.7, 'natation': 1.8, 'basketball': 1.75}
        tdee = bmr * activity_factors.get(sport, 1.7)
        
        if imc < 18.5:
            target_calories = tdee + 500
            recs.append({
                "categorie": "Nutrition",
                "conseil": f"Prise de masse: {int(target_calories)} kcal/jour. Protéines: 2g/kg de poids corporel.",
                "priorite": "Haute"
            })
        elif imc > 25:
            target_calories = tdee - 300
            recs.append({
                "categorie": "Nutrition",
                "conseil": f"Perte de poids: {int(target_calories)} kcal/jour. Priorité protéines, légumes, bonnes graisses.",
                "priorite": "Haute"
            })
        else:
            recs.append({
                "categorie": "Nutrition",
                "conseil": f"Maintenance: {int(tdee)} kcal/jour. Répartition: 50% glucides, 30% protéines, 20% lipides.",
                "priorite": "Moyenne"
            })
        
        # Recommandations spécifiques au sport
        if sport == 'natation' and athlete_data.get('volume_km_semaine', 0) > 35:
            recs.append({
                "categorie": "Nutrition",
                "conseil": "Volume élevé: augmenter glucides complexes (pâtes, riz complet) avant séances longues.",
                "priorite": "Moyenne"
            })
        
        return recs
    
    def _get_level_recommendations(self, athlete_data, sport):
        """Recommandations selon le niveau"""
        recs = []
        niveau = athlete_data.get('niveau', 'amateur')
        
        if niveau == 'international' or niveau == 'professionnel':
            recs.append({
                "categorie": "Performance",
                "conseil": "Suivi quotidien avec application mobile. Analyse de charge (ACWR) hebdomadaire.",
                "priorite": "Moyenne"
            })
            recs.append({
                "categorie": "Médical",
                "conseil": "Bilan sanguin semestriel, suivi du statut ferritine et vitamine D.",
                "priorite": "Haute"
            })
        elif niveau == 'national':
            recs.append({
                "categorie": "Performance",
                "conseil": "Planification saisonnière: 3 cycles de 4 semaines avec semaines de récupération.",
                "priorite": "Moyenne"
            })
        elif niveau == 'jeune' or niveau == 'junior':
            if athlete_data.get('age', 0) < 18:
                recs.append({
                    "categorie": "Développement",
                    "conseil": "Priorité à la technique et la coordination. Limiter volume intensité.",
                    "priorite": "Haute"
                })
        
        return recs