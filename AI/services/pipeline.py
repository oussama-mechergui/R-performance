# pipeline.py - Version complète corrigée

import logging
import pandas as pd
import numpy as np
from services.data_processor import DataProcessor
from services.sport_processor import SportProcessorFactory
from services.intelligent_analyzer import IntelligentAnalyzer
from services.advanced_recommender import AdvancedRecommender
from services.statistics_generator import StatisticsGenerator
from datetime import datetime
import json

logger = logging.getLogger(__name__)

class AnalysisPipeline:
    """Pipeline complet et intelligent d'analyse multi-sport."""
    
    def __init__(self):
        self.data_processor = DataProcessor()
        self.analyzer = IntelligentAnalyzer()
        self.recommender = AdvancedRecommender()
        self.stats_generator = StatisticsGenerator()
    
    def run_analysis(self, file_path: str, saison: str, sport_specialite: str) -> dict:
        """Exécute le pipeline complet."""
        logger.info(f"--- Démarrage du pipeline pour {sport_specialite.upper()} ---")
        
        # 1. Traitement des données brutes
        raw_data = self.data_processor.process_file(file_path)
        if not raw_data:
            logger.warning("Aucune donnée brute extraite du fichier.")
            return {"success": False, "error": "Aucune donnée trouvée dans le fichier."}
        
        # 2. Obtenir le processeur spécifique au sport et adapter les données
        sport_processor = SportProcessorFactory.get_processor(sport_specialite)
        normalized_data = []
        for athlete_raw in raw_data:
            normalized = sport_processor.process_athlete(athlete_raw, saison)
            if normalized:
                normalized_data.append(normalized)
        
        if not normalized_data:
            return {"success": False, "error": f"Aucun athlète valide pour le sport {sport_specialite}."}
        
        # 3. Analyse intelligente (statistiques avancées et calculs)
        analyzed_data = self.analyzer.analyze_batch(normalized_data, sport_specialite)
        
        # 4. Générer les recommandations avec date
        current_date = datetime.now().isoformat()
        for athlete in analyzed_data:
            recommendations = self.recommender.generate_recommendations(athlete, sport_specialite)
            for rec in recommendations:
                rec['date'] = current_date
            athlete['recommandations'] = recommendations
        
        # 5. Formater pour le frontend
        formatted_results = self._format_for_frontend(analyzed_data, saison, sport_specialite)
        
        # 6. Générer les graphiques
        charts = self.stats_generator.generate_all_charts(analyzed_data, sport_specialite)
        
        # 7. Statistiques globales
        global_stats = self._compute_global_stats(formatted_results)
        
        return {
            "success": True,
            "athletes": formatted_results,
            "statistiques": global_stats,
            "graphiques": charts
        }
    
    def _format_for_frontend(self, analyzed_data, saison, sport):
        """Formate les données analysées pour le frontend."""
        formatted = []
        for athlete in analyzed_data:
            
            # Calculer la valeur de l'athlète
            valeur_athlete = self._calculate_valeur_athlete(athlete, sport)
            
            # Calculer le pourcentage de risque de blessure
            pourcentage_blessure = self._calculate_blessure_risk(athlete, sport)
            
            # Calculer les métriques basketball si sport == 'basketball'
            basketball_metrics = {}
            if sport == 'basketball':
                basketball_metrics = self._calculate_basketball_metrics(athlete)
            
            # Formater les conseils avec leur date
            formatted_conseils = []
            for rec in athlete.get("recommandations", []):
                conseil_formatted = {
                    "categorie": rec.get("categorie", "Général"),
                    "conseil": rec.get("conseil", ""),
                    "priorite": rec.get("priorite", "Moyenne"),
                    "date": rec.get("date", datetime.now().isoformat())
                }
                formatted_conseils.append(conseil_formatted)
            
            # Construire indicateursSpecifiques pour la performance
            indicateurs_specifiques = {}
            
            if sport == 'football':
                indicateurs_specifiques = {
                    "vma": athlete.get("vma", 0),
                    "vo2max": athlete.get("vo2max", 0),
                    "distance_yo_yo": athlete.get("distanceYoYo", 0)
                }
            elif sport == 'natation':
                indicateurs_specifiques = {
                    "temps_100m": athlete.get("temps_100m", 0),
                    "volume_km_semaine": athlete.get("volume_km_semaine", 0),
                    "nage": athlete.get("nage", "")
                }
            elif sport == 'basketball':
                indicateurs_specifiques = {
                    "points_par_match": athlete.get("points_par_match", 0),
                    "rebonds_par_match": athlete.get("rebonds_par_match", 0),
                    "passes_par_match": athlete.get("passes_par_match", 0),
                    "interceptions_par_match": athlete.get("interceptions_par_match", 0),
                    "contres_par_match": athlete.get("contres_par_match", 0),
                    "per": athlete.get("per", 0),
                    "matchs_joues": athlete.get("matchs_joues", 0),
                    "temps_moyen_minutes": athlete.get("temps_moyen_minutes", 0),
                    "vo2max": athlete.get("vo2max", 0)
                }
            
            # Construire donneesSpecifiques pour la mesure avec métriques basketball
            donnees_specifiques = {
                "plis": athlete.get("plis", []),
                "mensurations": athlete.get("mensurations", []),
                "valeur_athlete": valeur_athlete,
                "pourcentage_blessure": pourcentage_blessure
            }
            
            # Ajouter les métriques basketball si disponibles
            if basketball_metrics:
                donnees_specifiques.update({
                    "true_shooting_pct": basketball_metrics.get("true_shooting_pct", 0),
                    "rebound_ratio": basketball_metrics.get("rebound_ratio", 0),
                    "assist_turnover_ratio": basketball_metrics.get("assist_turnover_ratio", 0),
                    "game_score": basketball_metrics.get("game_score", 0),
                    "per": basketball_metrics.get("per", 0),
                    "minutes_normalisees": basketball_metrics.get("minutes_normalisees", 0),
                    "points_per_possession": basketball_metrics.get("points_per_possession", 0),
                    "versatility_score": basketball_metrics.get("versatility_score", 0),
                    "performance_level": basketball_metrics.get("performance_level", ""),
                    "defensive_efficiency": basketball_metrics.get("defensive_efficiency", 0),
                    "added_value": basketball_metrics.get("added_value", 0),
                    "usage_rate": basketball_metrics.get("usage_rate", 0),
                    "field_goals_percentage": basketball_metrics.get("field_goals_percentage", 0),
                    "three_point_percentage": basketball_metrics.get("three_point_percentage", 0),
                    "free_throw_percentage": basketball_metrics.get("free_throw_percentage", 0),
                    "steals_per_game": basketball_metrics.get("steals_per_game", 0),
                    "blocks_per_game": basketball_metrics.get("blocks_per_game", 0),
                    "turnovers_per_game": basketball_metrics.get("turnovers_per_game", 0),
                    "fouls_per_game": basketball_metrics.get("fouls_per_game", 0),
                    "double_double": basketball_metrics.get("double_double", 0),
                    "triple_double": basketball_metrics.get("triple_double", 0),
                    "efficiency_rating": basketball_metrics.get("efficiency_rating", 0),
                    "plus_minus": basketball_metrics.get("plus_minus", 0),
                    "win_shares": basketball_metrics.get("win_shares", 0),
                    "box_plus_minus": basketball_metrics.get("box_plus_minus", 0),
                    "value_over_replacement": basketball_metrics.get("value_over_replacement", 0),
                    "true_hustle_score": basketball_metrics.get("true_hustle_score", 0),
                    "clutch_performance": basketball_metrics.get("clutch_performance", 0),
                    "consistency_score": basketball_metrics.get("consistency_score", 0),
                    "durability_score": basketball_metrics.get("durability_score", 0),
                    "leadership_index": basketball_metrics.get("leadership_index", 0),
                    "experience_level": basketball_metrics.get("experience_level", ""),
                    "role_efficiency": basketball_metrics.get("role_efficiency", 0)
                })
            
            formatted_athlete = {
                "licence": str(athlete.get("licence", "")),
                "nomComplet": athlete.get("nomComplet", ""),
                "dateNaissance": athlete.get("dateNaissance", ""),
                "age": athlete.get("age", 0),
                "categorie": athlete.get("categorie", ""),
                "poste": athlete.get("poste", ""),
                "taille": athlete.get("taille", 0),
                "poids": athlete.get("poids", 0),
                "plis": athlete.get("plis", []),
                "mensurations": athlete.get("mensurations", []),
                "saison": athlete.get("saison", saison),
                "mesure": {
                    "poids": athlete.get("poids", 0),
                    "taille": athlete.get("taille", 0),
                    "imc": athlete.get("imc", 0),
                    "pourcentageMG": athlete.get("pourcentage_mg", 0),
                    "donneesSpecifiques": donnees_specifiques
                },
                "performance": {
                    "vitesse": athlete.get("vitesse_max", 0),
                    "endurance": athlete.get("endurance_specifique", 0),
                    "force": athlete.get("force_estimee", 0),
                    "indicateursSpecifiques": indicateurs_specifiques
                },
                "conseils": formatted_conseils
            }
            
            formatted.append(formatted_athlete)
        return formatted
    
    def _compute_global_stats(self, athletes):
        """Calcule des statistiques globales sur les athlètes."""
        if not athletes:
            return {}
        
        ages = [a['age'] for a in athletes if a.get('age', 0) > 0]
        imcs = [a['mesure']['imc'] for a in athletes if a.get('mesure', {}).get('imc', 0) > 0]
        mgs = [a['mesure']['pourcentageMG'] for a in athletes if a.get('mesure', {}).get('pourcentageMG', 0) > 0]
        
        stats = {
            "total_athletes": len(athletes),
            "moyenne_age": round(np.mean(ages), 1) if ages else 0,
            "moyenne_imc": round(np.mean(imcs), 1) if imcs else 0,
            "moyenne_mg": round(np.mean(mgs), 1) if mgs else 0,
            "age_min": min(ages) if ages else 0,
            "age_max": max(ages) if ages else 0,
        }
        
        return stats
    
    def _calculate_basketball_metrics(self, athlete: dict) -> dict:
        """Calcule les métriques avancées spécifiques au basketball."""
        metrics = {}
        
        # Récupérer les données de base
        points = athlete.get('points_par_match', 0)
        rebounds = athlete.get('rebonds_par_match', 0)
        assists = athlete.get('passes_par_match', 0)
        steals = athlete.get('interceptions_par_match', 0)
        blocks = athlete.get('contres_par_match', 0)
        minutes = athlete.get('temps_moyen_minutes', 0)
        games = athlete.get('matchs_joues', 0)
        
        # Récupérer les données détaillées (si disponibles)
        fg_made = athlete.get('field_goals_made', points * 0.4)
        fg_attempted = athlete.get('field_goals_attempted', fg_made * 2)
        three_made = athlete.get('three_points_made', points * 0.2)
        three_attempted = athlete.get('three_points_attempted', three_made * 2.5)
        ft_made = athlete.get('free_throws_made', points * 0.2)
        ft_attempted = athlete.get('free_throws_attempted', ft_made * 1.2)
        off_rebounds = athlete.get('rebonds_offensifs_par_match', rebounds * 0.3)
        def_rebounds = athlete.get('rebonds_defensifs_par_match', rebounds * 0.7)
        turnovers = athlete.get('turnovers_par_match', 0)
        fouls = athlete.get('fautes_par_match', 2)
        
        # 1. Pourcentages de shoot
        metrics['field_goals_percentage'] = round((fg_made / fg_attempted * 100) if fg_attempted > 0 else 0, 2)
        metrics['three_point_percentage'] = round((three_made / three_attempted * 100) if three_attempted > 0 else 0, 2)
        metrics['free_throw_percentage'] = round((ft_made / ft_attempted * 100) if ft_attempted > 0 else 0, 2)
        
        # 2. True Shooting Percentage (TS%)
        if fg_attempted + 0.44 * ft_attempted > 0:
            metrics['true_shooting_pct'] = round(
                points / (2 * (fg_attempted + 0.44 * ft_attempted)) * 100,
                2
            )
        else:
            metrics['true_shooting_pct'] = 0
        
        # 3. Effective Field Goal Percentage (eFG%)
        metrics['effective_fg_pct'] = round(
            ((fg_made + 0.5 * three_made) / fg_attempted * 100) if fg_attempted > 0 else 0,
            2
        )
        
        # 4. Rebounds ratios
        metrics['rebound_ratio'] = round(def_rebounds / (off_rebounds + 0.001), 2)
        metrics['offensive_rebound_pct'] = round((off_rebounds / (off_rebounds + 0.001)) * 100, 2)
        metrics['defensive_rebound_pct'] = round((def_rebounds / (def_rebounds + 0.001)) * 100, 2)
        
        # 5. Assist/Turnover ratio
        metrics['assist_turnover_ratio'] = round(assists / (turnovers + 0.001), 2)
        
        # 6. Steals and Blocks per game
        metrics['steals_per_game'] = steals
        metrics['blocks_per_game'] = blocks
        metrics['turnovers_per_game'] = turnovers
        metrics['fouls_per_game'] = fouls
        
        # 7. Game Score
        game_score = (
            points + 0.4 * fg_made - 0.7 * fg_attempted - 0.4 * (ft_attempted - ft_made) +
            0.7 * off_rebounds + 0.3 * def_rebounds + steals + 0.7 * assists + 0.7 * blocks - 0.4 * fouls - turnovers
        )
        metrics['game_score'] = round(game_score, 2)
        
        # 8. Player Efficiency Rating (PER)
        metrics['per'] = athlete.get('per', 0)
        
        # 9. Minutes per game normalized
        metrics['minutes_normalisees'] = round(minutes, 2)
        
        # 10. Points per possession
        possessions = fg_attempted + 0.44 * ft_attempted + turnovers
        metrics['points_per_possession'] = round(points / (possessions + 0.001), 2)
        
        # 11. Versatility Score
        versatility = (
            (points / 30) * 0.3 +
            (assists / 10) * 0.25 +
            (rebounds / 15) * 0.25 +
            (steals / 3) * 0.1 +
            (blocks / 2) * 0.1
        )
        metrics['versatility_score'] = round(min(100, versatility * 100), 2)
        
        # 12. Performance Level
        if metrics['per'] >= 25:
            metrics['performance_level'] = "Excellent"
        elif metrics['per'] >= 18:
            metrics['performance_level'] = "Bon"
        elif metrics['per'] >= 12:
            metrics['performance_level'] = "Moyen"
        else:
            metrics['performance_level'] = "À améliorer"
        
        # 13. Defensive Efficiency
        metrics['defensive_efficiency'] = round(
            (steals * 1.5) + (blocks * 1.2) + (def_rebounds * 0.5),
            2
        )
        
        # 14. Added Value
        metrics['added_value'] = round((metrics['per'] - 15) * (minutes / 48) if minutes > 0 else 0, 2)
        
        # 15. Usage Rate
        if minutes > 0:
            usage_rate = (fg_attempted + 0.44 * ft_attempted + turnovers) * 40 / (minutes + 0.001)
            metrics['usage_rate'] = round(min(100, usage_rate), 2)
        else:
            metrics['usage_rate'] = 0
        
        # 16. Double-Double and Triple-Double
        double_double_count = 0
        triple_double_count = 0
        if points >= 10:
            if rebounds >= 10 or assists >= 10 or steals >= 10 or blocks >= 10:
                double_double_count += 1
            if (rebounds >= 10 and assists >= 10) or (rebounds >= 10 and steals >= 10) or (assists >= 10 and steals >= 10):
                triple_double_count += 1
        metrics['double_double'] = double_double_count
        metrics['triple_double'] = triple_double_count
        
        # 17. Efficiency Rating
        metrics['efficiency_rating'] = round(
            points + rebounds + assists + steals + blocks - fg_attempted - ft_attempted - turnovers,
            2
        )
        
        # 18. Plus/Minus
        metrics['plus_minus'] = round(points + assists + rebounds + steals + blocks - turnovers - fouls, 2)
        
        # 19. Win Shares
        metrics['win_shares'] = round((points + rebounds + assists + steals + blocks) / 100, 3)
        
        # 20. Box Plus/Minus
        metrics['box_plus_minus'] = round(
            (points + rebounds + assists + steals + blocks - turnovers) / (minutes + 0.001) * 10,
            2
        )
        
        # 21. Value Over Replacement Player
        metrics['value_over_replacement'] = round((metrics['per'] - 12) * (minutes / 48) if minutes > 0 else 0, 2)
        
        # 22. True Hustle Score
        metrics['true_hustle_score'] = round(
            (def_rebounds * 0.4) + (steals * 1.5) + (blocks * 1.2) + (assists * 0.3),
            2
        )
        
        # 23. Clutch Performance
        metrics['clutch_performance'] = round(points * 0.2 + assists * 0.15 + steals * 0.3, 2)
        
        # 24. Consistency Score
        metrics['consistency_score'] = round(70 + (metrics['per'] - 15) * 2, 2)
        metrics['consistency_score'] = min(100, max(0, metrics['consistency_score']))
        
        # 25. Durability Score
        if games >= 70:
            metrics['durability_score'] = 95
        elif games >= 60:
            metrics['durability_score'] = 85
        elif games >= 50:
            metrics['durability_score'] = 75
        elif games >= 40:
            metrics['durability_score'] = 65
        elif games >= 30:
            metrics['durability_score'] = 55
        else:
            metrics['durability_score'] = 45
        
        # 26. Leadership Index
        metrics['leadership_index'] = round(
            (assists * 0.4) + (games / 10) + (metrics['consistency_score'] * 0.3),
            2
        )
        
        # 27. Experience Level
        if games > 200:
            metrics['experience_level'] = "Vétéran"
        elif games > 100:
            metrics['experience_level'] = "Expérimenté"
        elif games > 50:
            metrics['experience_level'] = "Confirmé"
        elif games > 20:
            metrics['experience_level'] = "En progression"
        else:
            metrics['experience_level'] = "Rookie"
        
        # 28. Role Efficiency
        metrics['role_efficiency'] = round(
            (points * 0.2 + rebounds * 0.2 + assists * 0.3 + steals * 0.15 + blocks * 0.15) / 5 * 100,
            2
        )
        metrics['role_efficiency'] = min(100, metrics['role_efficiency'])
        
        return metrics
    
    def _calculate_valeur_athlete(self, athlete: dict, sport: str) -> float:
        """Calcule la valeur de l'athlète de manière dynamique (0-100)."""
        score = 0
        poids_total = 0
        
        # --- 1. CRITÈRES ANTHROPOMÉTRIQUES ---
        imc = athlete.get('imc', 0)
        if imc > 0:
            if sport == 'football':
                if 18.5 <= imc <= 25:
                    score += 25
                elif 25 < imc <= 28:
                    score += 15
                elif imc < 18.5:
                    score += 5
                else:
                    score += 0
                poids_total += 25
            
            elif sport == 'natation':
                if 18 <= imc <= 24:
                    score += 20
                elif 24 < imc <= 27:
                    score += 12
                elif imc < 18:
                    score += 5
                else:
                    score += 0
                poids_total += 20
            
            elif sport == 'basketball':
                if 19 <= imc <= 27:
                    score += 20
                elif 27 < imc <= 30:
                    score += 10
                elif imc < 19:
                    score += 5
                else:
                    score += 0
                poids_total += 20
        
        mg = athlete.get('pourcentage_mg', 0)
        if mg > 0:
            if sport == 'football':
                if 8 <= mg <= 15:
                    score += 20
                elif 15 < mg <= 20:
                    score += 10
                elif mg < 8:
                    score += 15
                else:
                    score += 0
                poids_total += 20
            
            elif sport == 'natation':
                if 9 <= mg <= 16:
                    score += 25
                elif 16 < mg <= 20:
                    score += 12
                elif mg < 9:
                    score += 15
                else:
                    score += 0
                poids_total += 25
            
            elif sport == 'basketball':
                if 7 <= mg <= 14:
                    score += 25
                elif 14 < mg <= 18:
                    score += 12
                elif mg < 7:
                    score += 15
                else:
                    score += 0
                poids_total += 25
        
        # --- 2. CRITÈRES DE PERFORMANCE ---
        if sport == 'football':
            vma = athlete.get('vma', 0)
            if vma > 0:
                if vma >= 18:
                    score += 25
                elif 16 <= vma < 18:
                    score += 20
                elif 14 <= vma < 16:
                    score += 12
                elif vma >= 12:
                    score += 5
                else:
                    score += 0
                poids_total += 25
            
            vo2max = athlete.get('vo2max', 0)
            if vo2max > 0:
                if vo2max >= 55:
                    score += 20
                elif 50 <= vo2max < 55:
                    score += 15
                elif 45 <= vo2max < 50:
                    score += 8
                elif vo2max >= 40:
                    score += 3
                else:
                    score += 0
                poids_total += 20
        
        elif sport == 'natation':
            temps_100 = athlete.get('temps_100m', 0)
            if temps_100 > 0:
                if temps_100 <= 50:
                    score += 30
                elif 50 < temps_100 <= 55:
                    score += 25
                elif 55 < temps_100 <= 60:
                    score += 18
                elif 60 < temps_100 <= 70:
                    score += 10
                elif temps_100 <= 80:
                    score += 5
                else:
                    score += 0
                poids_total += 30
            
            volume = athlete.get('volume_km_semaine', 0)
            if volume > 0:
                if volume >= 35:
                    score += 20
                elif 25 <= volume < 35:
                    score += 15
                elif 15 <= volume < 25:
                    score += 8
                elif volume >= 10:
                    score += 3
                else:
                    score += 0
                poids_total += 20
            
            vo2max = athlete.get('vo2max', 0)
            if vo2max > 0:
                if vo2max >= 60:
                    score += 20
                elif 55 <= vo2max < 60:
                    score += 15
                elif 50 <= vo2max < 55:
                    score += 10
                else:
                    score += 0
                poids_total += 20
        
        elif sport == 'basketball':
            per = athlete.get('per', 0)
            if per > 0:
                if per >= 20:
                    score += 30
                elif 15 <= per < 20:
                    score += 22
                elif 10 <= per < 15:
                    score += 12
                elif per >= 5:
                    score += 5
                else:
                    score += 0
                poids_total += 30
            
            points = athlete.get('points_par_match', 0)
            if points > 0:
                if points >= 18:
                    score += 20
                elif 12 <= points < 18:
                    score += 15
                elif 8 <= points < 12:
                    score += 8
                elif points >= 4:
                    score += 3
                else:
                    score += 0
                poids_total += 20
            
            rebounds = athlete.get('rebonds_par_match', 0)
            if rebounds > 0:
                if rebounds >= 8:
                    score += 15
                elif 5 <= rebounds < 8:
                    score += 10
                elif 3 <= rebounds < 5:
                    score += 5
                else:
                    score += 0
                poids_total += 15
        
        # --- 3. CRITÈRES GÉNÉRAUX ---
        age = athlete.get('age', 25)
        if 20 <= age <= 28:
            score += 5
        elif 29 <= age <= 32:
            score += 3
        elif age > 35:
            score += 1
        else:
            score += 4
        poids_total += 5
        
        taille = athlete.get('taille', 0)
        poids = athlete.get('poids', 0)
        if taille > 0 and poids > 0:
            ratio = poids / taille
            if sport == 'basketball':
                if 0.45 <= ratio <= 0.52:
                    score += 5
                elif 0.40 <= ratio < 0.45 or 0.52 < ratio <= 0.57:
                    score += 3
                else:
                    score += 1
            elif sport == 'football':
                if 0.40 <= ratio <= 0.47:
                    score += 5
                elif 0.35 <= ratio < 0.40 or 0.47 < ratio <= 0.52:
                    score += 3
                else:
                    score += 1
            else:
                if 0.38 <= ratio <= 0.44:
                    score += 5
                elif 0.33 <= ratio < 0.38 or 0.44 < ratio <= 0.49:
                    score += 3
                else:
                    score += 1
            poids_total += 5
        
        if poids_total > 0:
            valeur = (score / poids_total) * 100
        else:
            valeur = 50
        
        return round(min(100, max(0, valeur)), 2)
    
    def _calculate_blessure_risk(self, athlete: dict, sport: str) -> float:
        """Calcule le pourcentage de risque de blessure (0-100%)."""
        risque = 0
        poids_total = 0
        
        imc = athlete.get('imc', 0)
        if imc > 0:
            if sport == 'football':
                if imc < 18.5:
                    risque += 25
                elif imc > 28:
                    risque += 30
                elif imc > 25:
                    risque += 15
                else:
                    risque += 5
                poids_total += 25
            
            elif sport == 'natation':
                if imc < 18:
                    risque += 20
                elif imc > 27:
                    risque += 25
                elif imc > 24:
                    risque += 12
                else:
                    risque += 5
                poids_total += 20
            
            elif sport == 'basketball':
                if imc < 19:
                    risque += 20
                elif imc > 30:
                    risque += 35
                elif imc > 27:
                    risque += 20
                else:
                    risque += 5
                poids_total += 20
        
        mg = athlete.get('pourcentage_mg', 0)
        if mg > 0:
            if sport == 'football':
                if mg < 8:
                    risque += 25
                elif mg > 18:
                    risque += 30
                elif mg > 15:
                    risque += 15
                else:
                    risque += 5
                poids_total += 20
            
            elif sport == 'natation':
                if mg < 9:
                    risque += 20
                elif mg > 20:
                    risque += 30
                elif mg > 16:
                    risque += 15
                else:
                    risque += 5
                poids_total += 25
            
            elif sport == 'basketball':
                if mg < 7:
                    risque += 25
                elif mg > 18:
                    risque += 35
                elif mg > 14:
                    risque += 20
                else:
                    risque += 5
                poids_total += 25
        
        age = athlete.get('age', 25)
        if age > 32:
            risque += 20
            poids_total += 20
        elif age < 18:
            risque += 15
            poids_total += 20
        else:
            risque += 5
            poids_total += 20
        
        if sport == 'football':
            vma = athlete.get('vma', 0)
            if vma > 0 and vma < 14:
                risque += 20
                poids_total += 20
            
            vo2max = athlete.get('vo2max', 0)
            if vo2max > 0 and vo2max < 45:
                risque += 15
                poids_total += 15
        
        elif sport == 'natation':
            temps_100 = athlete.get('temps_100m', 0)
            if temps_100 > 0 and temps_100 > 70:
                risque += 20
                poids_total += 20
            
            volume = athlete.get('volume_km_semaine', 0)
            if volume > 50:
                risque += 25
                poids_total += 20
            elif volume > 40:
                risque += 12
                poids_total += 20
        
        elif sport == 'basketball':
            per = athlete.get('per', 0)
            if per > 0 and per < 10:
                risque += 20
                poids_total += 20
            
            points = athlete.get('points_par_match', 0)
            if points > 0 and points < 8:
                risque += 15
                poids_total += 15
        
        taille = athlete.get('taille', 0)
        poids = athlete.get('poids', 0)
        if taille > 0 and poids > 0:
            ratio = poids / taille
            if sport == 'basketball':
                if ratio > 0.55 or ratio < 0.38:
                    risque += 15
                elif ratio > 0.52:
                    risque += 8
                poids_total += 15
            
            elif sport == 'football':
                if ratio > 0.50 or ratio < 0.35:
                    risque += 15
                elif ratio > 0.47:
                    risque += 8
                poids_total += 15
            
            else:
                if ratio > 0.47 or ratio < 0.33:
                    risque += 15
                elif ratio > 0.44:
                    risque += 8
                poids_total += 15
        
        if poids_total > 0:
            risque_pct = (risque / poids_total) * 100
        else:
            risque_pct = 50
        
        return round(min(100, max(0, risque_pct)), 2)