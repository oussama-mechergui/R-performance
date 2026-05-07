import logging
import numpy as np
import pandas as pd

logger = logging.getLogger(__name__)

class IntelligentAnalyzer:
    """Analyseur intelligent qui calcule les métriques avancées."""
    
    def analyze_batch(self, athletes_data: list, sport: str) -> list:
        """Analyse un lot d'athlètes."""
        results = []
        for athlete in athletes_data:
            try:
                analyzed = self._analyze_single(athlete, sport)
                results.append(analyzed)
            except Exception as e:
                logger.error(f"Erreur analyse {athlete.get('licence')}: {e}")
                results.append(athlete)
        return results
    
    def _analyze_single(self, athlete: dict, sport: str) -> dict:
        """Analyse un athlète individuel."""
        
        # Calcul des percentiles par rapport à la base de connaissances
        athlete['percentiles'] = self._calculate_percentiles(athlete, sport)
        
        # Score de forme globale (0-100)
        athlete['forme_score'] = self._calculate_form_score(athlete, sport)
        
        # Niveau d'alerte (0-100)
        athlete['alerte_score'] = self._calculate_alerte_score(athlete, sport)
        
        return athlete
    
    def _calculate_percentiles(self, athlete: dict, sport: str) -> dict:
        """Calcule les percentiles basés sur des normes sportives."""
        percentiles = {}
        
        # Normes par sport (valeurs de référence)
        norms = {
            'football': {
                'vma': {'min': 14, 'max': 22, 'optimum': 18},
                'vo2max': {'min': 45, 'max': 65, 'optimum': 55},
                'imc': {'min': 18.5, 'max': 25, 'optimum': 22},
                'mg': {'min': 8, 'max': 15, 'optimum': 11}
            },
            'natation': {
                'vo2max': {'min': 50, 'max': 70, 'optimum': 60},
                'imc': {'min': 18, 'max': 24, 'optimum': 21},
                'mg': {'min': 9, 'max': 16, 'optimum': 12}
            },
            'basketball': {
                'per': {'min': 10, 'max': 30, 'optimum': 20},
                'vo2max': {'min': 48, 'max': 62, 'optimum': 55},
                'imc': {'min': 19, 'max': 27, 'optimum': 23},
                'mg': {'min': 7, 'max': 14, 'optimum': 10}
            }
        }
        
        sport_norms = norms.get(sport, norms['football'])
        
        for key, norm in sport_norms.items():
            if key in athlete:
                value = athlete[key]
                if value > 0:
                    if value < norm['min']:
                        percentiles[key] = 0
                    elif value > norm['max']:
                        percentiles[key] = 100
                    else:
                        percentiles[key] = round(((value - norm['min']) / (norm['max'] - norm['min'])) * 100, 1)
        
        return percentiles
    
    def _calculate_form_score(self, athlete: dict, sport: str) -> int:
        """Calcule un score de forme globale."""
        score = 50  # Base
        
        # Ajout des points basés sur les indicateurs
        if athlete.get('percentiles'):
            percentiles = athlete['percentiles']
            for key, value in percentiles.items():
                if key in ['vma', 'vo2max', 'per']:
                    score += value * 0.2
                elif key in ['imc', 'mg']:
                    # Pour IMC et MG, on veut être dans la zone optimale
                    if 40 <= value <= 60:
                        score += 15
                    elif 30 <= value <= 70:
                        score += 5
        
        # Ajustement basé sur l'âge
        age = athlete.get('age', 25)
        if age < 25:
            score += 5
        elif age > 32:
            score -= 5
        
        return min(100, max(0, int(score)))
    
    def _calculate_alerte_score(self, athlete: dict, sport: str) -> int:
        """Calcule un score d'alerte (risque de blessure/surcharge)."""
        alerte = 0
        
        # IMC hors normes
        imc = athlete.get('imc', 0)
        if imc > 0:
            if imc < 18.5 or imc > 28:
                alerte += 25
            elif imc > 25:
                alerte += 15
        
        # Masse grasse hors normes
        mg = athlete.get('pourcentage_mg', 0)
        if mg > 0:
            if mg < 8 or mg > 18:
                alerte += 20
            elif mg > 15:
                alerte += 10
        
        # Performance faible
        if sport == 'football' and athlete.get('vma', 0) < 14:
            alerte += 20
        elif sport == 'basketball' and athlete.get('per', 0) < 12:
            alerte += 20
        elif sport == 'natation' and athlete.get('vo2max', 0) < 50:
            alerte += 20
        
        return min(100, alerte)