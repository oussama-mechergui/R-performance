import json
import os
from datetime import datetime

class JsonGenerator:
    """Générateur de fichiers JSON"""
    
    @staticmethod
    def generate_output(analysis_results, output_path=None):
        """
        Générer le fichier JSON final
        """
        output = {
            "metadata": {
                "generated_at": datetime.now().isoformat(),
                "total_athletes": len(analysis_results),
                "version": "1.0"
            },
            "athletes": analysis_results
        }
        
        if output_path:
            with open(output_path, 'w', encoding='utf-8') as f:
                json.dump(output, f, indent=2, ensure_ascii=False)
            return output_path
        
        return output
    
    @staticmethod
    def format_for_frontend(analysis_results):
        """
        Formater les résultats pour le frontend avec TOUS les champs requis
        """
        formatted = []
        
        for athlete in analysis_results:
            # Extraire les données calculées
            calculs = athlete.get("calculs", {})
            analyses = athlete.get("analyses", {})
            
            # S'assurer que tous les champs requis sont présents
            dashboard = {
                "licence": athlete.get("licence", ""),
                "nomAthlete": athlete.get("nomComplet", ""),
                "dateNaissance": athlete.get("dateNaissance", None),
                "age": athlete.get("age", 0),
                "catégorie": athlete.get("categorie", ""),
                "poste": athlete.get("poste", ""),
                "saison": athlete.get("saison", "2025/2026")
            }
            
            mesure = {
                "dateMesure": datetime.now().isoformat(),
                "typeMesure": "Anthropométrique",
                "poids": athlete.get("poids"),
                "taille": athlete.get("taille"),
                "imc": calculs.get("imc"),
                "pourcentageMG": calculs.get("pourcentage_mg"),
                "donneesSpecifiques": {
                    "mens_t": calculs.get("mens_t"),
                    "plis": athlete.get("plis", []),
                    "mensurations": athlete.get("mensurations", [])
                }
            }
            
            # Supprimer les clés None pour éviter les problèmes JSON
            mesure = {k: v for k, v in mesure.items() if v is not None}
            if "donneesSpecifiques" in mesure:
                mesure["donneesSpecifiques"] = {k: v for k, v in mesure["donneesSpecifiques"].items() if v is not None}
            
            performance = None
            if athlete.get("distanceYoYo"):
                # Utiliser les valeurs estimées si disponibles
                performance = {
                    "date": datetime.now().isoformat(),
                    "vitesse": athlete.get("vitesse_estimee", 0),
                    "endurance": athlete.get("endurance_estimee", 0),
                    "force": athlete.get("force_estimee", 0),
                    "indicateursSpecifiques": {
                        "vma": calculs.get("vma"),
                        "vo2max": calculs.get("vo2max"),
                        "distance_yo_yo": athlete.get("distanceYoYo")
                    }
                }
                # Supprimer les clés None
                if performance["indicateursSpecifiques"]:
                    performance["indicateursSpecifiques"] = {k: v for k, v in performance["indicateursSpecifiques"].items() if v is not None}
            
            # Construire l'athlète formaté
            formatted_athlete = {
                "licence": athlete.get("licence"),
                "nomComplet": athlete.get("nomComplet"),
                "dateNaissance": athlete.get("dateNaissance"),
                "age": athlete.get("age"),
                "categorie": athlete.get("categorie"),
                "poste": athlete.get("poste"),
                "taille": athlete.get("taille"),
                "poids": athlete.get("poids"),
                "plis": athlete.get("plis", []),
                "mensurations": athlete.get("mensurations", []),
                "distanceYoYo": athlete.get("distanceYoYo"),
                "saison": athlete.get("saison", "2025/2026"),
                "dashboard": dashboard,
                "mesure": mesure,
                "performance": performance,
                "conseils": []
            }
            
            # Ajouter les conseils
            for rec in athlete.get("recommandations", []):
                formatted_athlete["conseils"].append({
                    "categorie": rec.get("categorie", "Général"),
                    "conseil": rec.get("conseil", ""),
                    "priorite": rec.get("priorite", "Moyenne")
                })
            
            formatted.append(formatted_athlete)
        
        return formatted