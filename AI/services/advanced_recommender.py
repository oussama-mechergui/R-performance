# advanced_recommender.py - Version corrigée avec toutes les clés

import logging

logger = logging.getLogger(__name__)

class AdvancedRecommender:
    """Système de recommandation avancé."""
    
    def __init__(self):
        self.expert_thresholds = {
            'football': {
                'imc': {'min': 18.5, 'max': 25, 'optimum': 22},
                'mg': {'min': 8, 'max': 15, 'optimum': 11},
                'vma': {'min': 14, 'max': 22, 'optimum': 18},
                'vo2max': {'min': 45, 'max': 65, 'optimum': 55},
            },
            'natation': {
                'imc': {'min': 18, 'max': 24, 'optimum': 21},
                'mg': {'min': 9, 'max': 16, 'optimum': 12},
                'vo2max': {'min': 50, 'max': 70, 'optimum': 60},
                'volume_km': {'min': 20, 'max': 50, 'optimum': 35},
            },
            'basketball': {
                'imc': {'min': 19, 'max': 27, 'optimum': 23},
                'mg': {'min': 7, 'max': 14, 'optimum': 10},
                'per': {'min': 10, 'max': 30, 'optimum': 20},
                'points': {'min': 8, 'max': 25, 'optimum': 16},
            }
        }
        
        self.recommendation_templates = {
            'imc_low': {
                'football': "IMC trop faible. Programme de prise de masse avec diététicien. Augmentez l'apport calorique de 500 kcal/jour.",
                'natation': "IMC trop faible pour la natation. Renforcement musculaire et apport calorique adapté.",
                'basketball': "Poids insuffisant pour le poste. Programme de musculation et nutrition hypercalorique."
            },
            'imc_high': {
                'football': "Surpoids détecté. Objectif : réduction de {} points d'IMC. Réduisez les sucres rapides, augmentez les protéines.",
                'natation': "Surpoids impactant la flottabilité. Déficit calorique modéré et séances aquatiques spécifiques.",
                'basketball': "Poids excessif pour le poste. Déficit calorique et travail spécifique de mobilité."
            },
            'mg_high': {
                'football': "Masse grasse élevée ({}%). 3 séances de HIIT/semaine de 20 min à 85% FCmax.",
                'natation': "Masse grasse impactant la performance. Travail de résistance en eau et HIIT.",
                'basketball': "Masse grasse élevée ({}%). Renforcement musculaire et HIIT 3x/semaine."
            },
            'vma_low': {
                'football': "VMA faible ({} km/h). Fractionné court 30/30 à 100% VMA, 2x/semaine."
            },
            'vo2max_low': {
                'football': "VO2max faible ({}). Sorties longues à 70% FCmax 2x/semaine (45 min).",
                'natation': "VO2max faible. Travail d'endurance fondamentale et fractionné en eau libre.",
                'basketball': "VO2max faible. Sorties longues en footing et travail intermittent spécifique."
            },
            'per_low': {
                'basketball': "Player Efficiency Rating faible ({}). Travail du shoot et lecture du jeu."
            }
        }
    
    def generate_recommendations(self, athlete_data: dict, sport: str) -> list:
        """Génère des recommandations personnalisées."""
        recommendations = []
        
        # Normaliser le nom du sport
        sport = sport.lower()
        
        # S'assurer que le sport est reconnu
        if sport not in self.expert_thresholds:
            logger.warning(f"Sport non reconnu: {sport}, utilisation de 'football'")
            sport = 'football'
        
        thresholds = self.expert_thresholds[sport]
        
        # 1. Recommandations basées sur l'IMC
        imc = athlete_data.get('imc', 0)
        if imc > 0:
            if imc < thresholds['imc']['min']:
                rec = self._create_recommendation(
                    "Nutrition & Santé",
                    self.recommendation_templates['imc_low'].get(sport, self.recommendation_templates['imc_low']['football']),
                    "Haute"
                )
                recommendations.append(rec)
            elif imc > thresholds['imc']['max']:
                diff = round(imc - thresholds['imc']['max'], 1)
                msg = self.recommendation_templates['imc_high'].get(sport, self.recommendation_templates['imc_high']['football'])
                rec = self._create_recommendation(
                    "Nutrition",
                    msg.format(diff),
                    "Haute"
                )
                recommendations.append(rec)
            # Zone d'alerte : proche des limites (dans 1.5 points)
            elif imc < thresholds['imc']['min'] + 1.5:
                rec = self._create_recommendation(
                    "Nutrition",
                    f"IMC légèrement bas ({round(imc, 1)}). Surveillez votre apport calorique.",
                    "Moyenne"
                )
                recommendations.append(rec)
            elif imc > thresholds['imc']['max'] - 1.5:
                rec = self._create_recommendation(
                    "Nutrition",
                    f"IMC en zone haute ({round(imc, 1)}). Maintenez un bon équilibre alimentaire.",
                    "Moyenne"
                )
                recommendations.append(rec)
        
        # 2. Recommandations basées sur la masse grasse
        mg = athlete_data.get('pourcentage_mg', 0)
        if mg > 0:
            if mg > thresholds['mg']['max']:
                msg = self.recommendation_templates['mg_high'].get(sport, self.recommendation_templates['mg_high']['football'])
                rec = self._create_recommendation(
                    "Nutrition & Physique",
                    msg.format(round(mg, 1)),
                    "Haute"
                )
                recommendations.append(rec)
            elif mg < thresholds['mg']['min']:
                rec = self._create_recommendation(
                    "Nutrition",
                    f"%MG très bas ({round(mg, 1)}%). Risque de carences. Consultez un nutritionniste.",
                    "Haute"
                )
                recommendations.append(rec)
            # Zone d'alerte : proche des limites (dans 2 points)
            elif mg > thresholds['mg']['max'] - 2:
                rec = self._create_recommendation(
                    "Nutrition",
                    f"%MG en zone haute ({round(mg, 1)}%). Surveillez l'alimentation et l'activité.",
                    "Moyenne"
                )
                recommendations.append(rec)
            elif mg < thresholds['mg']['min'] + 2:
                rec = self._create_recommendation(
                    "Nutrition",
                    f"%MG en zone basse ({round(mg, 1)}%). Assurez un apport énergétique suffisant.",
                    "Moyenne"
                )
                recommendations.append(rec)
        
        # 3. Recommandations spécifiques au sport
        if sport == 'football':
            vma = athlete_data.get('vma', 0)
            if vma > 0 and vma < thresholds['vma']['min']:
                rec = self._create_recommendation(
                    "Aérobie",
                    self.recommendation_templates['vma_low']['football'].format(round(vma, 1)),
                    "Haute"
                )
                recommendations.append(rec)
            elif vma > 0 and vma < thresholds['vma']['min'] + 2:
                rec = self._create_recommendation(
                    "Aérobie",
                    f"VMA correcte mais améliorable ({round(vma, 1)} km/h). 1 séance de fractionné/semaine.",
                    "Moyenne"
                )
                recommendations.append(rec)
            
            vo2max = athlete_data.get('vo2max', 0)
            if vo2max > 0 and vo2max < thresholds['vo2max']['min']:
                rec = self._create_recommendation(
                    "Endurance",
                    self.recommendation_templates['vo2max_low']['football'].format(round(vo2max, 1)),
                    "Moyenne"
                )
                recommendations.append(rec)
            elif vo2max > 0 and vo2max < thresholds['vo2max']['min'] + 5:
                rec = self._create_recommendation(
                    "Endurance",
                    f"VO2max correcte ({round(vo2max, 1)}). Maintenir avec sorties longues 1x/semaine.",
                    "Moyenne"
                )
                recommendations.append(rec)
        
        elif sport == 'natation':
            volume = athlete_data.get('volume_km_semaine', 0)
            if volume > 0 and volume < thresholds['volume_km']['min']:
                rec = self._create_recommendation(
                    "Volume",
                    f"Volume d'entraînement faible ({round(volume, 1)} km/sem). Augmentez progressivement jusqu'à 35 km/sem.",
                    "Haute"
                )
                recommendations.append(rec)
            elif volume > 0 and volume < thresholds['volume_km']['min'] + 5:
                rec = self._create_recommendation(
                    "Volume",
                    f"Volume d'entraînement correct ({round(volume, 1)} km/sem). Progression possible.",
                    "Moyenne"
                )
                recommendations.append(rec)
            
            temps_100 = athlete_data.get('temps_100m', 0)
            if temps_100 > 0:
                if temps_100 > 70:
                    rec = self._create_recommendation(
                        "Technique",
                        f"Temps 100m à améliorer ({round(temps_100, 1)}s). Travail spécifique sur la technique et la glisse.",
                        "Haute"
                    )
                    recommendations.append(rec)
                elif temps_100 > 60:
                    rec = self._create_recommendation(
                        "Technique",
                        f"Temps 100m correct ({round(temps_100, 1)}s). Travail technique pour descendre sous les 60s.",
                        "Moyenne"
                    )
                    recommendations.append(rec)
            
            vo2max = athlete_data.get('vo2max', 0)
            if vo2max > 0 and vo2max < thresholds['vo2max']['min']:
                rec = self._create_recommendation(
                    "Endurance",
                    self.recommendation_templates['vo2max_low']['natation'].format(round(vo2max, 1)),
                    "Moyenne"
                )
                recommendations.append(rec)
        
        elif sport == 'basketball':
            per = athlete_data.get('per', 0)
            if per > 0 and per < thresholds['per']['min']:
                rec = self._create_recommendation(
                    "Performance",
                    self.recommendation_templates['per_low']['basketball'].format(round(per, 1)),
                    "Haute"
                )
                recommendations.append(rec)
            elif per > 0 and per < thresholds['per']['min'] + 3:
                rec = self._create_recommendation(
                    "Performance",
                    f"PER correct ({round(per, 1)}) mais améliorable. Travail sur l'efficacité offensive.",
                    "Moyenne"
                )
                recommendations.append(rec)
            
            points = athlete_data.get('points_par_match', 0)
            if points > 0 and points < thresholds['points']['min']:
                rec = self._create_recommendation(
                    "Technique offensive",
                    f"Score faible ({round(points, 1)} pts). Travail du shoot: 200 tirs/séance.",
                    "Haute"
                )
                recommendations.append(rec)
            elif points > 0 and points < thresholds['points']['min'] + 3:
                rec = self._create_recommendation(
                    "Technique offensive",
                    f"Scoring correct ({round(points, 1)} pts). Diversifier les options offensives.",
                    "Moyenne"
                )
                recommendations.append(rec)
        
        # 4. Recommandations générales (priorité Basse car non spécifiques)
        general_recs = [
            self._create_recommendation(
                "Prévention",
                "Exercices de renforcement musculaire 2x/semaine (gainage, ischios, adducteurs).",
                "Basse"
            ),
            self._create_recommendation(
                "Récupération",
                "Sommeil: 8h minimum. Hydratation: 2-3L/jour. Étirements post-entraînement.",
                "Basse"
            )
        ]
        recommendations.extend(general_recs)
        
        # Limiter à 8 recommandations
        return recommendations[:8]
    
    def _create_recommendation(self, categorie: str, conseil: str, priorite: str) -> dict:
        """Crée un dictionnaire de recommandation standardisé."""
        return {
            "categorie": categorie,
            "conseil": conseil,
            "priorite": priorite
        }