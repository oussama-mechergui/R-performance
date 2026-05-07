# sport_processor.py - Version complète avec intégration des modèles

import logging
import math
import pandas as pd
import numpy as np
from datetime import datetime
import sys
import os

# Ajouter le chemin parent pour importer les modèles
sys.path.append(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
from models.anthropometric_model import AnthropometricModel
from models.performance_model import PerformanceModel

logger = logging.getLogger(__name__)

class SportProcessor:
    """Classe de base pour tous les processeurs de sport."""
    
    def __init__(self):
        self.anthropometric = AnthropometricModel()
        self.performance = PerformanceModel()
    
    def _extract_base_data(self, athlete_data: dict, saison: str) -> dict:
        """Extrait les données de base communes à tous les sports."""
        return {
            "licence": athlete_data.get("licence", athlete_data.get("code_licence", "")),
            "nomComplet": athlete_data.get("nomComplet", athlete_data.get("nom", "")),
            "dateNaissance": athlete_data.get("dateNaissance", athlete_data.get("date_naissance", "")),
            "age": self._calculate_age(athlete_data.get("dateNaissance", athlete_data.get("date_naissance", ""))),
            "categorie": athlete_data.get("categorie", athlete_data.get("category", "")),
            "poste": athlete_data.get("poste", athlete_data.get("position", "")),
            "taille": self._safe_float(athlete_data.get("taille", athlete_data.get("taille_cm", 0))),
            "poids": self._safe_float(athlete_data.get("poids", athlete_data.get("poids_kg", 0))),
            "plis": athlete_data.get("plis", [0, 0, 0, 0]),
            "mensurations": athlete_data.get("mensurations", [0, 0, 0, 0, 0, 0]),
            "saison": saison,
            "sexe": athlete_data.get("sexe", athlete_data.get("gender", "M")),
            "niveau": athlete_data.get("niveau", athlete_data.get("level", "amateur"))
        }
    
    def _calculate_age(self, birth_date_str):
        """Calcule l'âge à partir d'une date de naissance."""
        if not birth_date_str:
            return 25
        try:
            if isinstance(birth_date_str, str):
                for fmt in ["%Y-%m-%d", "%d/%m/%Y", "%Y/%m/%d", "%d-%m-%Y"]:
                    try:
                        birth_date = datetime.strptime(birth_date_str, fmt)
                        today = datetime.now()
                        age = today.year - birth_date.year
                        if today.month < birth_date.month or (today.month == birth_date.month and today.day < birth_date.day):
                            age -= 1
                        return max(age, 0)
                    except:
                        continue
            return 25
        except:
            return 25
    
    def _safe_float(self, value):
        """Convertit une valeur en float de manière sécurisée."""
        try:
            if value is None or value == '':
                return 0
            if isinstance(value, (int, float)):
                return float(value)
            return float(str(value).replace(',', '.'))
        except:
            return 0
    
    def calculate_imc(self, poids, taille):
        """Calcule l'IMC en utilisant le modèle."""
        return self.anthropometric.calculate_imc(poids, taille)
    
    def calculate_mg(self, age, plis, sport, sexe="M"):
        """Calcule le %MG en utilisant le modèle."""
        return self.anthropometric.calculate_pourcentage_mg(age, plis, sport, sexe)
    
    def process_athlete(self, athlete_data: dict, saison: str) -> dict:
        raise NotImplementedError


class FootballProcessor(SportProcessor):
    """Processeur spécifique pour le football."""
    
    def process_athlete(self, athlete_data, saison):
        athlete = self._extract_base_data(athlete_data, saison)
        athlete['sport'] = 'football'
        
        # Récupérer les données spécifiques football
        athlete['distanceYoYo'] = self._safe_float(athlete_data.get('distanceYoYo', athlete_data.get('distance', 0)))
        
        # Calculs avec les modèles
        athlete['imc'] = self.calculate_imc(athlete['poids'], athlete['taille'])
        athlete['pourcentage_mg'] = self.calculate_mg(athlete['age'], athlete.get('plis', [0,0,0,0]), 'football', athlete.get('sexe', 'M'))
        
        # Calculs de performance avec le modèle PerformanceModel
        if athlete['distanceYoYo'] > 0:
            athlete['vma'] = self.performance.calculate_vma(
                athlete['distanceYoYo'], 
                athlete['poste'], 
                athlete['niveau'],
                athlete['age'],
                'football'
            )
            
            athlete['vo2max'] = self.performance.calculate_vo2max(
                athlete['distanceYoYo'],
                athlete['age'],
                athlete['poste'],
                'football',
                athlete['niveau']
            )
            
            athlete['vitesse_max'] = self.performance.estimate_vitesse_max(
                athlete['distanceYoYo'], 
                athlete['vma']
            )
            
            athlete['endurance_specifique'] = self.performance.estimate_endurance_specifique(
                athlete['poste'], 
                athlete['vo2max'],
                'football'
            )
        else:
            athlete['vma'] = 0
            athlete['vo2max'] = 0
            athlete['vitesse_max'] = 0
            athlete['endurance_specifique'] = 0
        
        athlete['force_estimee'] = round(athlete['poids'] / 10, 2) if athlete['poids'] > 0 else 0
        
        athlete['indicateurs_specifiques'] = {
            'vma': athlete['vma'],
            'vo2max': athlete['vo2max'],
            'distance_yo_yo': athlete['distanceYoYo'],
            'forme_score': athlete.get('forme_score', 50),
            'alerte_score': athlete.get('alerte_score', 0)
        }
        
        return athlete


class NatationProcessor(SportProcessor):
    """Processeur spécifique pour la natation."""
    
    def process_athlete(self, athlete_data, saison):
        athlete = self._extract_base_data(athlete_data, saison)
        athlete['sport'] = 'natation'
        
        # Extraire les données spécifiques natation
        specialite = athlete_data.get('specialite', {})
        athlete['nage'] = athlete_data.get('nage', specialite.get('nage', ''))
        athlete['distance_favorite'] = self._safe_float(athlete_data.get('distance_favorite', specialite.get('distance_favorite', 0)))
        athlete['niveau'] = athlete_data.get('niveau', specialite.get('niveau', athlete.get('niveau', 'amateur')))
        
        # Performances en temps
        performances = athlete_data.get('performances', {})
        temps_100 = athlete_data.get('meilleur_temps_100m', performances.get('meilleur_temps_100m', 0))
        athlete['temps_100m'] = self._convert_time_to_seconds(temps_100)
        
        temps_200 = athlete_data.get('meilleur_temps_200m', performances.get('meilleur_temps_200m', 0))
        athlete['temps_200m'] = self._convert_time_to_seconds(temps_200)
        
        # Volume d'entraînement
        entrainement = athlete_data.get('entrainement', {})
        athlete['volume_km_semaine'] = self._safe_float(athlete_data.get('volume_km_semaine', entrainement.get('volume_km_semaine', 0)))
        
        # Calculs avec les modèles
        athlete['imc'] = self.calculate_imc(athlete['poids'], athlete['taille'])
        athlete['pourcentage_mg'] = self.calculate_mg(athlete['age'], athlete.get('plis', [0,0,0,0]), 'natation', athlete.get('sexe', 'M'))
        
        # Calculs spécifiques natation
        if athlete['temps_100m'] > 0:
            athlete['vitesse_moyenne_100m'] = round(100 / athlete['temps_100m'], 2)
            athlete['indice_efficacite'] = round(athlete['vitesse_moyenne_100m'] * athlete['taille'], 2)
        
        # Évaluation VO2max avec le modèle
        athlete['vo2max'] = self.performance.calculate_vo2max(
            athlete['temps_100m'] if athlete['temps_100m'] > 0 else 50,
            athlete['age'],
            athlete['nage'],
            'natation',
            athlete['niveau']
        )
        
        athlete['endurance_specifique'] = self.performance.estimate_endurance_specifique(
            athlete['nage'],
            athlete['vo2max'],
            'natation'
        )
        
        athlete['force_estimee'] = round(athlete['poids'] / 10, 2) if athlete['poids'] > 0 else 0
        athlete['vitesse_max'] = athlete.get('vitesse_moyenne_100m', 0) * 3.6
        
        athlete['indicateurs_specifiques'] = {
            'nage': athlete['nage'],
            'vo2max': athlete['vo2max'],
            'temps_100m': athlete['temps_100m'],
            'volume_km_semaine': athlete['volume_km_semaine'],
            'indice_efficacite': athlete.get('indice_efficacite', 0),
            'forme_score': athlete.get('forme_score', 50),
            'alerte_score': athlete.get('alerte_score', 0)
        }
        
        return athlete
    
    def _convert_time_to_seconds(self, time_val):
        """Convertit un temps en secondes."""
        if not time_val:
            return 0
        try:
            if isinstance(time_val, (int, float)):
                return float(time_val)
            time_str = str(time_val)
            if ':' in time_str:
                parts = time_str.split(':')
                if len(parts) == 2:
                    return int(parts[0]) * 60 + float(parts[1])
            return float(time_str)
        except:
            return 0


class BasketballProcessor(SportProcessor):
    """Processeur spécifique pour le basketball."""
    
    def process_athlete(self, athlete_data, saison):
        athlete = self._extract_base_data(athlete_data, saison)
        athlete['sport'] = 'basketball'
        
        # Extraire les données spécifiques basketball
        athlete['numero_maillot'] = athlete_data.get('numero_maillot', 0)
        
        # ========== LECTURE DES STATISTIQUES BASKETBALL ==========
        # Initialiser avec des valeurs par défaut
        athlete['points_par_match'] = 0
        athlete['rebonds_par_match'] = 0
        athlete['passes_par_match'] = 0
        athlete['interceptions_par_match'] = 0
        athlete['contres_par_match'] = 0
        athlete['matchs_joues'] = 0
        athlete['temps_moyen_minutes'] = 0
        
        # Lire depuis l'objet 'statistiques'
        if 'statistiques' in athlete_data:
            stats = athlete_data['statistiques']
            athlete['points_par_match'] = self._safe_float(stats.get('points_par_match', 0))
            athlete['rebonds_par_match'] = self._safe_float(stats.get('rebonds_par_match', 0))
            athlete['passes_par_match'] = self._safe_float(stats.get('passes_par_match', 0))
            athlete['interceptions_par_match'] = self._safe_float(stats.get('interceptions_par_match', 0))
            athlete['contres_par_match'] = self._safe_float(stats.get('contres_par_match', 0))
            logger.info(f"📊 Statistiques lues pour {athlete['nomComplet']}: points={athlete['points_par_match']}, rebonds={athlete['rebonds_par_match']}")
        
        # Lire depuis les champs directs (priorité)
        athlete['points_par_match'] = self._safe_float(athlete_data.get('points_par_match', athlete['points_par_match']))
        athlete['rebonds_par_match'] = self._safe_float(athlete_data.get('rebonds_par_match', athlete['rebonds_par_match']))
        athlete['passes_par_match'] = self._safe_float(athlete_data.get('passes_par_match', athlete['passes_par_match']))
        athlete['interceptions_par_match'] = self._safe_float(athlete_data.get('interceptions_par_match', athlete['interceptions_par_match']))
        athlete['contres_par_match'] = self._safe_float(athlete_data.get('contres_par_match', athlete['contres_par_match']))
        
        # Lire les performances
        if 'performances' in athlete_data:
            perfs = athlete_data['performances']
            athlete['matchs_joues'] = perfs.get('matchs_joues', 0)
            athlete['temps_moyen_minutes'] = self._safe_float(perfs.get('temps_moyen_minutes', 0))
            logger.info(f"🏀 Performances lues pour {athlete['nomComplet']}: matchs={athlete['matchs_joues']}, minutes={athlete['temps_moyen_minutes']}")
        
        # Lire depuis les champs directs
        athlete['matchs_joues'] = athlete_data.get('matchs_joues', athlete['matchs_joues'])
        athlete['temps_moyen_minutes'] = self._safe_float(athlete_data.get('temps_moyen_minutes', athlete['temps_moyen_minutes']))
        
        # Niveau
        athlete['niveau'] = athlete_data.get('niveau', athlete.get('niveau', 'amateur'))
        
        # Calculs avec les modèles
        athlete['imc'] = self.calculate_imc(athlete['poids'], athlete['taille'])
        athlete['pourcentage_mg'] = self.calculate_mg(athlete['age'], athlete.get('plis', [0,0,0,0]), 'basketball', athlete.get('sexe', 'M'))
        
        # Calcul du Player Efficiency Rating (PER)
        if athlete['points_par_match'] > 0:
            athlete['per'] = round(athlete['points_par_match'] + 
                                0.5 * athlete['rebonds_par_match'] + 
                                0.8 * athlete['passes_par_match'] + 
                                1.2 * athlete['interceptions_par_match'] + 
                                1.5 * athlete['contres_par_match'], 2)
            
            # Évaluation des capacités athlétiques
            athlete['vitesse_max'] = round(5 + (athlete['points_par_match'] / 10), 2)
            athlete['endurance_specifique'] = round(70 + (athlete['rebonds_par_match'] * 2), 2)
            athlete['force_estimee'] = round(athlete['poids'] / 7, 2) if athlete['poids'] > 0 else 0
            
            # VO2max estimée
            athlete['vo2max'] = self.performance.calculate_vo2max(
                athlete['temps_moyen_minutes'] * 10 if athlete['temps_moyen_minutes'] > 0 else 500,
                athlete['age'],
                athlete['poste'],
                'basketball',
                athlete['niveau']
            )
            logger.info(f"🏀 Calculs pour {athlete['nomComplet']}: PER={athlete['per']}, VO2max={athlete['vo2max']}")
        else:
            athlete['per'] = 0
            athlete['vitesse_max'] = 0
            athlete['endurance_specifique'] = 0
            athlete['force_estimee'] = 0
            athlete['vo2max'] = 0
            logger.warning(f"⚠️ Pas de points pour {athlete['nomComplet']}, PER non calculé")
        
        # Log final pour déboguer
        logger.info(f"✅ Basketball data final pour {athlete['nomComplet']}:")
        logger.info(f"   - points_par_match: {athlete['points_par_match']}")
        logger.info(f"   - rebonds_par_match: {athlete['rebonds_par_match']}")
        logger.info(f"   - passes_par_match: {athlete['passes_par_match']}")
        logger.info(f"   - interceptions_par_match: {athlete['interceptions_par_match']}")
        logger.info(f"   - contres_par_match: {athlete['contres_par_match']}")
        logger.info(f"   - per: {athlete['per']}")
        logger.info(f"   - matchs_joues: {athlete['matchs_joues']}")
        logger.info(f"   - temps_moyen_minutes: {athlete['temps_moyen_minutes']}")
        
        athlete['indicateurs_specifiques'] = {
            'points_par_match': athlete['points_par_match'],
            'rebonds_par_match': athlete['rebonds_par_match'],
            'passes_par_match': athlete['passes_par_match'],
            'interceptions_par_match': athlete['interceptions_par_match'],
            'contres_par_match': athlete['contres_par_match'],
            'per': athlete['per'],
            'vo2max': athlete['vo2max'],
            'matchs_joues': athlete['matchs_joues'],
            'temps_moyen_minutes': athlete['temps_moyen_minutes'],
            'forme_score': athlete.get('forme_score', 50),
            'alerte_score': athlete.get('alerte_score', 0)
        }
        
        return athlete


class SportProcessorFactory:
    """Fabrique qui retourne le bon processeur selon le sport."""
    
    @staticmethod
    def get_processor(sport_specialite):
        sport = sport_specialite.lower() if sport_specialite else 'football'
        if sport == 'football':
            return FootballProcessor()
        elif sport == 'natation':
            return NatationProcessor()
        elif sport == 'basketball':
            return BasketballProcessor()
        else:
            logger.warning(f"Sport inconnu: {sport}. Utilisation du processeur Football par défaut.")
            return FootballProcessor()