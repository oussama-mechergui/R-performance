from models.anthropometric_model import AnthropometricModel
from models.performance_model import PerformanceModel
from models.recommender_model import RecommenderModel

class Calculator:
    """Calculateur principal avec modèles pro"""
    
    def __init__(self):
        self.anthropometric = AnthropometricModel()
        self.performance = PerformanceModel()
        self.recommender = RecommenderModel()
    
    def analyze_athlete(self, athlete_data):
        """Analyse un seul athlète avec protections"""
        
        # Valeurs par défaut
        results = {
            "licence": athlete_data.get("licence", ""),
            "nomComplet": athlete_data.get("nomComplet", ""),
            "dateNaissance": athlete_data.get("dateNaissance", ""),
            "age": athlete_data.get("age", 25),
            "categorie": athlete_data.get("categorie", ""),
            "poste": athlete_data.get("poste", ""),
            "taille": athlete_data.get("taille", 0),
            "poids": athlete_data.get("poids", 0),
            "plis": athlete_data.get("plis", [0,0,0,0]),
            "mensurations": athlete_data.get("mensurations", [0]*6),
            "distanceYoYo": athlete_data.get("distanceYoYo", 0),
            "saison": athlete_data.get("saison", "2025/2026"),
            "calculs": {},
            "analyses": {},
            "recommandations": [],
            "nutrition_plan": []
        }
        
        try:
            # Calculs anthropométriques
            if results["poids"] > 0 and results["taille"] > 0:
                imc = self.anthropometric.calculate_imc(
                    results["poids"], 
                    results["taille"]
                )
                results["calculs"]["imc"] = imc
                results["analyses"]["imc_interpretation"] = self.anthropometric.interpret_imc(imc)
            
            # %MG - avec vérification
            if results["plis"] and len(results["plis"]) >= 4 and sum(results["plis"]) > 0:
                mg = self.anthropometric.calculate_pourcentage_mg(
                    results["age"],
                    results["plis"][:4],
                    sport=results["poste"]
                )
                results["calculs"]["pourcentage_mg"] = mg
            
            # Calculs performance
            if results["distanceYoYo"] and results["distanceYoYo"] > 0:
                distance = results["distanceYoYo"]
                
                vma = self.performance.calculate_vma(
                    distance, 
                    results["poste"]
                )
                
                vo2max = self.performance.calculate_vo2max(
                    distance,
                    results["age"],
                    results["poste"]
                )
                
                vitesse = self.performance.estimate_vitesse_max(distance, vma)
                endurance = self.performance.estimate_endurance_specifique(
                    results["poste"], 
                    vo2max
                )
                
                results["calculs"]["vma"] = vma
                results["calculs"]["vo2max"] = vo2max
                results["calculs"]["vitesse_max"] = vitesse
                results["calculs"]["endurance_specifique"] = endurance
                results["calculs"]["force_estimee"] = round(results["poids"] / 10, 2) if results["poids"] > 0 else 0
            
            # Recommandations
            results["recommandations"] = self.recommender.generate_pro_recommendations(
                results,
                results["calculs"]
            )
            
        except Exception as e:
            print(f"Erreur dans analyze_athlete: {e}")
        
        return results
    
    def analyze_batch(self, athletes_data):
        """Analyse un lot d'athlètes"""
        results = []
        for athlete in athletes_data:
            try:
                analysis = self.analyze_athlete(athlete)
                results.append(analysis)
            except Exception as e:
                print(f"Erreur pour {athlete.get('licence')}: {str(e)}")
                results.append({
                    "licence": athlete.get("licence"),
                    "nomComplet": athlete.get("nomComplet"),
                    "error": str(e)
                })
        return results