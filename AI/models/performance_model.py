import numpy as np
import pandas as pd
from sklearn.ensemble import RandomForestRegressor, GradientBoostingRegressor
from sklearn.preprocessing import StandardScaler
import joblib
import os

class PerformanceModel:
    """Modèle avancé de prédiction des performances avec ML"""
    
    def __init__(self):
        self.vma_model = None
        self.vo2max_model = None
        self.performance_predictor = None
        self.scaler = StandardScaler()
        self._load_models()
    
    def _load_models(self):
        """Charge les modèles ML pré-entraînés"""
        models_dir = os.path.join(os.path.dirname(__file__), 'models')
        try:
            vma_path = os.path.join(models_dir, 'vma_predictor.pkl')
            if os.path.exists(vma_path):
                self.vma_model = joblib.load(vma_path)
            
            vo2max_path = os.path.join(models_dir, 'vo2max_predictor.pkl')
            if os.path.exists(vo2max_path):
                self.vo2max_model = joblib.load(vo2max_path)
        except:
            self.vma_model = None
            self.vo2max_model = None
    
    def calculate_vma(self, distance, poste="Milieu", niveau="professionnel", age=25, sport='football'):
        """Prédit la VMA avec ML si disponible"""
        if not distance or distance <= 0:
            return 0
        
        # Si modèle ML disponible
        if self.vma_model and sport == 'football':
            try:
                features = np.array([[distance, 
                                      self._poste_to_code(poste, sport),
                                      self._niveau_to_code(niveau),
                                      age]])
                vma = self.vma_model.predict(features)[0]
                return round(vma, 2)
            except:
                pass
        
        # Formule calibrée (pente et intercept validés sur données terrain)
        vma_base = 0.005 * distance + 8.0
        
        # Ajustements selon sport et poste
        if sport == 'football':
            vma_base = self._adjust_vma_football(vma_base, poste, niveau)
        elif sport == 'natation':
            vma_base = self._adjust_vma_natation(vma_base, distance, niveau)
        elif sport == 'basketball':
            vma_base = self._adjust_vma_basketball(vma_base, poste, niveau)
        
        return round(vma_base, 2)
    
    def _adjust_vma_football(self, vma, poste, niveau):
        """Ajustements VMA football"""
        # Coefficients spécifiques d'abord, puis génériques en fallback
        coeff_poste = {
            "Gardien de but": 0.90,
            "Gardien": 0.90,
            "Défenseur central": 0.96,
            "Défenseur": 0.96,
            "Latéral": 1.02,
            "Milieu défensif": 1.04,
            "Milieu relayeur": 1.06,
            "Milieu offensif": 1.03,
            "Milieu": 1.04,
            "Ailier": 1.03,
            "Attaquant": 1.00
        }
        
        # Matching bidirectionnel : vérifie clé dans poste ET poste dans clé
        matched = False
        for key in coeff_poste:
            if key.lower() in poste.lower() or poste.lower() in key.lower():
                vma *= coeff_poste[key]
                matched = True
                break
        
        # Ajustements par niveau (calibrés pour réduire le biais)
        if niveau == "jeune":
            vma *= 0.93
        elif niveau == "amateur":
            vma *= 0.93
        elif niveau == "international":
            vma *= 1.03
        elif niveau == "national":
            vma *= 1.01
        
        return vma
    
    def _adjust_vma_natation(self, vma, distance, niveau):
        """Ajustements VMA natation (basé sur temps 100m)"""
        if distance > 0:
            # Conversion distance natation en VMA estimée
            temps_100 = distance / 100 if distance < 100 else 100 / (distance / 100)
            if temps_100 < 50:
                vma = 22 - (temps_100 / 10)
            else:
                vma = 18 - ((temps_100 - 50) / 10)
        
        if niveau == "international":
            vma *= 1.05
        elif niveau == "national":
            vma *= 1.02
        
        return max(12, min(vma, 24))
    
    def _adjust_vma_basketball(self, vma, poste, niveau):
        """Ajustements VMA basketball"""
        if "pivot" in poste.lower():
            vma *= 0.92
        elif "meneur" in poste.lower():
            vma *= 1.08
        elif "ailier" in poste.lower():
            vma *= 1.05
        
        if niveau == "professionnel":
            vma *= 1.03
        
        return vma
    
    def calculate_vo2max(self, distance, age, poste, sport='football', niveau='amateur'):
        """Prédit le VO2max avec ML"""
        if not distance or distance <= 0:
            return 0
        
        if self.vo2max_model:
            try:
                features = np.array([[distance, age, 
                                      self._poste_to_code(poste, sport),
                                      self._niveau_to_code(niveau)]])
                vo2max = self.vo2max_model.predict(features)[0]
                return round(vo2max, 2)
            except:
                pass
        
        # Formule calibrée (pente augmentée, intercept réduit pour corriger le biais)
        vo2max_base = 0.0117 * distance + 31.5
        
        # Correction d'âge renforcée (0.008/an au lieu de 0.005)
        if age > 30:
            vo2max_base *= (1 - ((age - 30) * 0.008))
        
        # Ajustements sportifs
        if sport == 'natation':
            vo2max_base *= 1.04  # Nageurs ont meilleur VO2max
        elif sport == 'basketball':
            vo2max_base *= 0.98
        
        return round(vo2max_base, 2)
    
    def predict_performance_evolution(self, historical_data, sport):
        """Prédit l'évolution des performances sur 3 mois"""
        if not historical_data or len(historical_data) < 3:
            return self._default_prediction(sport)
        
        try:
            # Simple régression linéaire sur les données
            x = np.arange(len(historical_data)).reshape(-1, 1)
            y = np.array(historical_data)
            
            from sklearn.linear_model import LinearRegression
            model = LinearRegression()
            model.fit(x, y)
            
            # Prédiction sur 3 mois (12 semaines)
            future_x = np.arange(len(historical_data), len(historical_data) + 12).reshape(-1, 1)
            predictions = model.predict(future_x)
            
            return {
                'trend': 'positive' if model.coef_[0] > 0 else 'negative',
                'current': y[-1],
                'predicted_3months': predictions[-1],
                'improvement': ((predictions[-1] - y[-1]) / y[-1]) * 100,
                'confidence': min(95, len(historical_data) * 10)
            }
        except:
            return self._default_prediction(sport)
    
    def _default_prediction(self, sport):
        """Prédiction par défaut"""
        return {
            'trend': 'stable',
            'current': 0,
            'predicted_3months': 0,
            'improvement': 0,
            'confidence': 50
        }
    
    def _poste_to_code(self, poste, sport):
        """Convertit poste en code numérique"""
        codes = {
            'football': {
                'gardien': 0, 'defenseur': 1, 'milieu': 2, 'attaquant': 3
            },
            'natation': {
                'sprint': 0, 'demi-fond': 1, 'fond': 2
            },
            'basketball': {
                'meneur': 0, 'arriere': 1, 'ailier': 2, 'pivot': 3
            }
        }
        sport_codes = codes.get(sport, codes['football'])
        for key in sport_codes:
            if key in poste.lower():
                return sport_codes[key]
        return 2
    
    def _niveau_to_code(self, niveau):
        """Convertit niveau en code"""
        niveaux = {'debutant': 0, 'amateur': 1, 'national': 2, 'professionnel': 3, 'international': 4}
        return niveaux.get(niveau.lower(), 1)
    
    def estimate_vitesse_max(self, distance, vma):
        """Estimation de la vitesse max"""
        if not distance or distance <= 0:
            return 0
        vitesse = 5.5 + (distance / 1000) * 2.5
        return round(vitesse, 2)
    
    def estimate_endurance_specifique(self, poste, vo2max, sport='football'):
        """Estimation de l'endurance spécifique"""
        if not vo2max or vo2max <= 0:
            return 0
        
        endurance_map = {
            'football': {
                "Gardien": vo2max / 6,
                "Défenseur": vo2max / 5.5,
                "Milieu": vo2max / 5,
                "Attaquant": vo2max / 5.2
            },
            'natation': {
                "Sprint": vo2max / 6.5,
                "Demi-fond": vo2max / 5.8,
                "Fond": vo2max / 5
            },
            'basketball': {
                "Meneur": vo2max / 5.3,
                "Arrière": vo2max / 5.5,
                "Ailier": vo2max / 5.7,
                "Pivot": vo2max / 6
            }
        }
        
        sport_map = endurance_map.get(sport, endurance_map['football'])
        for key in sport_map:
            if key.lower() in poste.lower():
                return round(sport_map[key], 2)
        
        return round(vo2max / 5.5, 2)
    
    def calculate_fatigue_index(self, recent_performances):
        """Calcule l'indice de fatigue basé sur les performances récentes"""
        if len(recent_performances) < 3:
            return 0
        
        # Variation des performances
        variations = []
        for i in range(1, len(recent_performances)):
            if recent_performances[i-1] > 0:
                var = (recent_performances[i] - recent_performances[i-1]) / recent_performances[i-1]
                variations.append(var)
        
        if not variations:
            return 0
        
        # Si les performances diminuent, fatigue augmente
        avg_variation = np.mean(variations)
        fatigue = max(0, min(100, 50 - (avg_variation * 100)))
        
        return round(fatigue)