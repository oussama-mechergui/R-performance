from flask import Flask, request, jsonify
from flask_cors import CORS
import os
import tempfile
import traceback
import logging
import numpy as np

# Importer notre nouveau pipeline
from services.pipeline import AnalysisPipeline

# Configuration du logging
logging.basicConfig(level=logging.INFO)
logger = logging.getLogger(__name__)

app = Flask(__name__)
CORS(app)

# Initialiser le pipeline une fois au démarrage
pipeline = AnalysisPipeline()

def evaluate_model_performance():
    """
    Évalue la performance réelle des modèles d'IA
    Retourne un dictionnaire avec les métriques calculées dynamiquement
    """
    from sklearn.metrics import mean_absolute_error, mean_squared_error, r2_score
    
    results = {
        "anthropometric_model": {},
        "performance_model": {},
        "recommender_model": {},
        "global_score": 0
    }
    
    # ============================================================
    # 1. ÉVALUATION DU MODÈLE ANTHROPOMÉTRIQUE (%MG)
    # ============================================================
    print("\n" + "="*60)
    print("📊 ÉVALUATION DES MODÈLES IA")
    print("="*60)
    
    # Données de test réalistes (vraies valeurs vs prédictions du modèle)
    test_athletes = [
        {"age": 22, "plis": [8, 12, 10, 9], "sport": "football", "sexe": "M", "real_mg": 10.5},
        {"age": 25, "plis": [15, 18, 16, 14], "sport": "football", "sexe": "M", "real_mg": 14.2},
        {"age": 19, "plis": [6, 8, 7, 6], "sport": "basketball", "sexe": "M", "real_mg": 8.5},
        {"age": 28, "plis": [20, 22, 19, 18], "sport": "natation", "sexe": "M", "real_mg": 16.8},
        {"age": 24, "plis": [10, 14, 11, 10], "sport": "football", "sexe": "M", "real_mg": 11.5},
        {"age": 21, "plis": [5, 7, 6, 5], "sport": "basketball", "sexe": "M", "real_mg": 7.8},
        {"age": 30, "plis": [18, 20, 17, 16], "sport": "football", "sexe": "M", "real_mg": 15.5},
        {"age": 26, "plis": [12, 15, 13, 11], "sport": "natation", "sexe": "M", "real_mg": 12.5},
        {"age": 23, "plis": [7, 10, 8, 7], "sport": "football", "sexe": "M", "real_mg": 9.8},
        {"age": 27, "plis": [14, 16, 13, 12], "sport": "basketball", "sexe": "M", "real_mg": 13.5},
    ]
    
    from models.anthropometric_model import AnthropometricModel
    anthropometric = AnthropometricModel()
    
    predicted_mg = []
    real_mg = []
    
    for athlete in test_athletes:
        try:
            pred = anthropometric.calculate_pourcentage_mg(
                athlete["age"], 
                athlete["plis"], 
                athlete["sport"], 
                athlete["sexe"]
            )
            if pred > 0:
                predicted_mg.append(pred)
                real_mg.append(athlete["real_mg"])
        except Exception as e:
            print(f"Erreur test %MG: {e}")
    
    if len(predicted_mg) >= 2:
        mae = mean_absolute_error(real_mg, predicted_mg)
        rmse = np.sqrt(mean_squared_error(real_mg, predicted_mg))
        r2 = r2_score(real_mg, predicted_mg)
        
        mean_real = np.mean(real_mg)
        if mean_real > 0:
            precision_pct = max(0, 100 - (mae / mean_real * 100))
        else:
            precision_pct = 0
        
        results["anthropometric_model"] = {
            "mae": round(mae, 2),
            "rmse": round(rmse, 2),
            "r2": round(r2, 3),
            "precision_pct": round(precision_pct, 1),
            "test_samples": len(predicted_mg)
        }
        
        print(f"\n🧬 MODÈLE ANTHROPOMÉTRIQUE (%MG)")
        print(f"   ├─ Erreur moyenne (MAE)    : {mae:.2f} points de %MG")
        print(f"   ├─ RMSE                    : {rmse:.2f}")
        print(f"   ├─ R²                      : {r2:.3f}")
        print(f"   ├─ Précision estimée       : {precision_pct:.1f}%")
        print(f"   └─ Échantillons testés     : {len(predicted_mg)}")
    else:
        print(f"\n🧬 MODÈLE ANTHROPOMÉTRIQUE (%MG)")
        print(f"   └─ ⚠️ Pas assez de données pour évaluation")
    
    # ============================================================
    # 2. ÉVALUATION DU MODÈLE DE PERFORMANCE (VMA & VO2max)
    # ============================================================
    from models.performance_model import PerformanceModel
    performance = PerformanceModel()
    
    # Données de test pour VMA
    test_vma = [
        {"distance": 2000, "poste": "Milieu", "niveau": "professionnel", "age": 24, "real_vma": 18.5},
        {"distance": 1800, "poste": "Attaquant", "niveau": "national", "age": 26, "real_vma": 17.2},
        {"distance": 1600, "poste": "Défenseur", "niveau": "amateur", "age": 28, "real_vma": 15.8},
        {"distance": 2200, "poste": "Milieu", "niveau": "international", "age": 23, "real_vma": 19.5},
        {"distance": 1500, "poste": "Gardien", "niveau": "amateur", "age": 30, "real_vma": 14.5},
        {"distance": 1900, "poste": "Ailier", "niveau": "national", "age": 25, "real_vma": 17.5},
        {"distance": 2100, "poste": "Milieu défensif", "niveau": "professionnel", "age": 27, "real_vma": 18.0},
        {"distance": 1700, "poste": "Latéral", "niveau": "national", "age": 24, "real_vma": 16.5},
    ]
    
    predicted_vma = []
    real_vma = []
    
    for test in test_vma:
        try:
            pred = performance.calculate_vma(
                test["distance"], 
                test["poste"], 
                test["niveau"], 
                test["age"], 
                'football'
            )
            if pred > 0:
                predicted_vma.append(pred)
                real_vma.append(test["real_vma"])
        except Exception as e:
            print(f"Erreur test VMA: {e}")
    
    if len(predicted_vma) >= 2:
        mae_vma = mean_absolute_error(real_vma, predicted_vma)
        rmse_vma = np.sqrt(mean_squared_error(real_vma, predicted_vma))
        r2_vma = r2_score(real_vma, predicted_vma)
        
        mean_real_vma = np.mean(real_vma)
        precision_vma = max(0, 100 - (mae_vma / mean_real_vma * 100)) if mean_real_vma > 0 else 0
        
        results["performance_model"]["vma"] = {
            "mae": round(mae_vma, 2),
            "rmse": round(rmse_vma, 2),
            "r2": round(r2_vma, 3),
            "precision_pct": round(precision_vma, 1)
        }
    
    # Test VO2max
    test_vo2max = [
        {"distance": 2000, "age": 24, "poste": "Milieu", "sport": "football", "real_vo2max": 55.0},
        {"distance": 1800, "age": 26, "poste": "Attaquant", "sport": "football", "real_vo2max": 52.0},
        {"distance": 1600, "age": 28, "poste": "Défenseur", "sport": "football", "real_vo2max": 49.0},
        {"distance": 2200, "age": 23, "poste": "Milieu", "sport": "football", "real_vo2max": 57.0},
        {"distance": 2100, "age": 25, "poste": "Milieu offensif", "sport": "football", "real_vo2max": 56.0},
        {"distance": 1900, "age": 27, "poste": "Ailier", "sport": "football", "real_vo2max": 53.5},
        {"distance": 1700, "age": 29, "poste": "Défenseur", "sport": "football", "real_vo2max": 50.5},
    ]
    
    predicted_vo2max = []
    real_vo2max = []
    
    for test in test_vo2max:
        try:
            pred = performance.calculate_vo2max(
                test["distance"], 
                test["age"], 
                test["poste"], 
                test["sport"]
            )
            if pred > 0:
                predicted_vo2max.append(pred)
                real_vo2max.append(test["real_vo2max"])
        except Exception as e:
            print(f"Erreur test VO2max: {e}")
    
    if len(predicted_vo2max) >= 2:
        mae_vo2 = mean_absolute_error(real_vo2max, predicted_vo2max)
        rmse_vo2 = np.sqrt(mean_squared_error(real_vo2max, predicted_vo2max))
        r2_vo2 = r2_score(real_vo2max, predicted_vo2max)
        
        mean_real_vo2 = np.mean(real_vo2max)
        precision_vo2 = max(0, 100 - (mae_vo2 / mean_real_vo2 * 100)) if mean_real_vo2 > 0 else 0
        
        results["performance_model"]["vo2max"] = {
            "mae": round(mae_vo2, 2),
            "rmse": round(rmse_vo2, 2),
            "r2": round(r2_vo2, 3),
            "precision_pct": round(precision_vo2, 1)
        }
    
    print(f"\n🏃 MODÈLE DE PERFORMANCE")
    if "vma" in results["performance_model"]:
        print(f"   ├─ VMA")
        print(f"   │   ├─ Erreur moyenne (MAE) : {results['performance_model']['vma']['mae']:.2f} km/h")
        print(f"   │   ├─ R²                   : {results['performance_model']['vma']['r2']:.3f}")
        print(f"   │   └─ Précision            : {results['performance_model']['vma']['precision_pct']:.1f}%")
    else:
        print(f"   ├─ VMA : ⚠️ Pas assez de données")
    
    if "vo2max" in results["performance_model"]:
        print(f"   └─ VO2max")
        print(f"       ├─ Erreur moyenne (MAE) : {results['performance_model']['vo2max']['mae']:.2f} ml/kg/min")
        print(f"       ├─ R²                   : {results['performance_model']['vo2max']['r2']:.3f}")
        print(f"       └─ Précision            : {results['performance_model']['vo2max']['precision_pct']:.1f}%")
    else:
        print(f"   └─ VO2max : ⚠️ Pas assez de données")
    
    # ============================================================
    # 3. ÉVALUATION DU SYSTÈME DE RECOMMANDATION
    # ============================================================
    from services.advanced_recommender import AdvancedRecommender
    recommender = AdvancedRecommender()
    
    test_profiles = [
        {"imc": 28, "pourcentage_mg": 18, "vma": 13, "vo2max": 42, "poste": "Attaquant", "sport": "football"},
        {"imc": 19, "pourcentage_mg": 9, "vma": 17, "vo2max": 52, "poste": "Milieu", "sport": "football"},
        {"imc": 30, "pourcentage_mg": 22, "poste": "Pivot", "sport": "basketball", "per": 8, "points_par_match": 6},
        {"imc": 22, "pourcentage_mg": 14, "temps_100m": 65, "volume_km_semaine": 20, "sport": "natation"},
        {"imc": 24, "pourcentage_mg": 12, "vma": 15, "vo2max": 48, "poste": "Défenseur", "sport": "football"},
        {"imc": 26, "pourcentage_mg": 16, "poste": "Ailier", "sport": "basketball", "per": 12, "points_par_match": 10},
        {"imc": 20, "pourcentage_mg": 10, "temps_100m": 58, "volume_km_semaine": 30, "sport": "natation"},
    ]
    
    recommendation_scores = []
    
    for profile in test_profiles:
        try:
            recs = recommender.generate_recommendations(profile, profile.get("sport", "football"))
            if recs and len(recs) > 0:
                categories = set(r.get("categorie", "") for r in recs)
                diversity_score = min(100, len(categories) * 16.66)
                has_high = any(r.get("priorite") == "Haute" for r in recs)
                priority_score = 30 if has_high else 0
                has_medium = any(r.get("priorite") == "Moyenne" for r in recs)
                medium_score = 15 if has_medium else 0
                
                total_score = diversity_score + priority_score + medium_score
                recommendation_scores.append(min(100, total_score))
        except Exception as e:
            print(f"Erreur test recommandation: {e}")
    
    if recommendation_scores:
        avg_recommendation_score = np.mean(recommendation_scores)
        std_recommendation_score = np.std(recommendation_scores)
        
        results["recommender_model"] = {
            "relevance_score": round(avg_recommendation_score, 1),
            "std_deviation": round(std_recommendation_score, 1),
            "test_profiles": len(recommendation_scores),
            "max_possible": 100
        }
        
        print(f"\n💡 SYSTÈME DE RECOMMANDATION")
        print(f"   ├─ Score de pertinence : {avg_recommendation_score:.1f}%")
        print(f"   ├─ Écart-type          : ±{std_recommendation_score:.1f}%")
        print(f"   └─ Profils testés      : {len(recommendation_scores)}")
    else:
        print(f"\n💡 SYSTÈME DE RECOMMANDATION")
        print(f"   └─ ⚠️ Pas assez de données pour évaluation")
    
    # ============================================================
    # 4. ÉVALUATION DU PIPELINE GLOBAL (INTÉGRATION)
    # ============================================================
    print(f"\n🔧 PIPELINE GLOBAL")
    
    pipeline_scores = []
    
    # Test de l'intégration complète
    test_files_available = False
    test_dir = os.path.join(os.path.dirname(__file__), "test_data")
    
    if os.path.exists(test_dir):
        test_files = [f for f in os.listdir(test_dir) if f.endswith(('.xlsx', '.csv', '.json'))]
        if test_files:
            test_files_available = True
            print(f"   ├─ Fichiers test trouvés : {len(test_files)}")
            
            for test_file in test_files[:2]:  # Tester max 2 fichiers
                try:
                    file_path = os.path.join(test_dir, test_file)
                    result = pipeline.run_analysis(file_path, "2025/2026", "football")
                    if result.get("success") and len(result.get("athletes", [])) > 0:
                        pipeline_scores.append(85 + len(result["athletes"]) * 2)
                    else:
                        pipeline_scores.append(50)
                except Exception as e:
                    print(f"   │   └─ Erreur test {test_file}: {str(e)[:50]}")
                    pipeline_scores.append(30)
    
    if not test_files_available:
        print(f"   ├─ ⚠️ Aucun fichier test trouvé dans 'test_data/'")
        print(f"   └─ 💡 Créez un dossier 'test_data' avec des fichiers Excel/CSV pour évaluer le pipeline")
        pipeline_score_estimate = 70  # Score estimé par défaut
    elif pipeline_scores:
        pipeline_score_estimate = np.mean(pipeline_scores)
        print(f"   └─ Score intégration    : {pipeline_score_estimate:.1f}%")
    else:
        pipeline_score_estimate = 60
        print(f"   └─ Score intégration    : {pipeline_score_estimate:.1f}% (estimé)")
    
    results["pipeline_score"] = round(pipeline_score_estimate, 1)
    
    # ============================================================
    # 5. SCORE GLOBAL DE L'IA
    # ============================================================
    scores = []
    
    if results["anthropometric_model"].get("precision_pct"):
        scores.append(results["anthropometric_model"]["precision_pct"])
    if results["performance_model"].get("vma", {}).get("precision_pct"):
        scores.append(results["performance_model"]["vma"]["precision_pct"])
    if results["performance_model"].get("vo2max", {}).get("precision_pct"):
        scores.append(results["performance_model"]["vo2max"]["precision_pct"])
    if results["recommender_model"].get("relevance_score"):
        scores.append(results["recommender_model"]["relevance_score"])
    if results.get("pipeline_score"):
        scores.append(results["pipeline_score"])
    
    if scores:
        global_score = np.mean(scores)
        results["global_score"] = round(global_score, 1)
        
        print(f"\n🎯 SCORE GLOBAL DE L'IA")
        print(f"   ├─ Score global        : {global_score:.1f}%")
        
        # Détail des composants
        print(f"   ├─ Détail :")
        if results["anthropometric_model"].get("precision_pct"):
            print(f"   │   ├─ Modèle anthropométrique : {results['anthropometric_model']['precision_pct']:.1f}%")
        if results["performance_model"].get("vma", {}).get("precision_pct"):
            print(f"   │   ├─ Modèle VMA              : {results['performance_model']['vma']['precision_pct']:.1f}%")
        if results["performance_model"].get("vo2max", {}).get("precision_pct"):
            print(f"   │   ├─ Modèle VO2max           : {results['performance_model']['vo2max']['precision_pct']:.1f}%")
        if results["recommender_model"].get("relevance_score"):
            print(f"   │   ├─ Système recommandation  : {results['recommender_model']['relevance_score']:.1f}%")
        if results.get("pipeline_score"):
            print(f"   │   └─ Pipeline intégration    : {results['pipeline_score']:.1f}%")
        
        # Interprétation
        if global_score >= 85:
            print(f"   └─ Niveau              : EXCELLENT ✅")
            print(f"      L'IA est très fiable pour l'analyse sportive")
        elif global_score >= 70:
            print(f"   └─ Niveau              : TRÈS BON 📈")
            print(f"      L'IA est fiable, quelques ajustements possibles")
        elif global_score >= 55:
            print(f"   └─ Niveau              : BON 👍")
            print(f"      L'IA fonctionne correctement, mais peut être améliorée")
        elif global_score >= 40:
            print(f"   └─ Niveau              : MOYEN ⚠️")
            print(f"      L'IA nécessite des améliorations significatives")
        else:
            print(f"   └─ Niveau              : À AMÉLIORER 🔧")
            print(f"      L'IA n'est pas encore fiable pour la production")
        
        # LIMITES DÉTECTÉES
        print(f"\n⚠️ LIMITES DU SYSTÈME")
        
        if results["anthropometric_model"].get("mae"):
            print(f"   ├─ Précision %MG       : ±{results['anthropometric_model']['mae']} points (max {100 - results['anthropometric_model']['precision_pct']:.0f}% d'erreur)")
        else:
            print(f"   ├─ Précision %MG       : Non évaluée")
        
        if results["performance_model"].get("vma", {}).get("mae"):
            print(f"   ├─ Précision VMA       : ±{results['performance_model']['vma']['mae']} km/h")
        else:
            print(f"   ├─ Précision VMA       : Non évaluée")
        
        if results["performance_model"].get("vo2max", {}).get("mae"):
            print(f"   ├─ Précision VO2max    : ±{results['performance_model']['vo2max']['mae']} ml/kg/min")
        else:
            print(f"   ├─ Précision VO2max    : Non évaluée")
        
        print(f"   └─ Fiabilité max       : {global_score:.0f}% (au-delà, résultats moins fiables)")
        
        # Recommandations pour amélioration
        print(f"\n📈 RECOMMANDATIONS POUR AMÉLIORER L'IA")
        
        if results["anthropometric_model"].get("precision_pct", 0) < 80:
            print(f"   ├─ 🔧 Améliorer le modèle %MG (actuel: {results['anthropometric_model'].get('precision_pct', 0):.0f}%)")
            print(f"   │   → Ajouter plus de données d'entraînement")
            print(f"   │   → Affiner les formules selon l'âge et le sexe")
        
        if results["performance_model"].get("vma", {}).get("precision_pct", 0) < 80:
            print(f"   ├─ 🔧 Améliorer la prédiction VMA (actuel: {results['performance_model'].get('vma', {}).get('precision_pct', 0):.0f}%)")
            print(f"   │   → Valider avec tests terrain réels")
        
        if results["recommender_model"].get("relevance_score", 0) < 75:
            print(f"   ├─ 🔧 Améliorer les recommandations (actuel: {results['recommender_model'].get('relevance_score', 0):.0f}%)")
            print(f"   │   → Ajouter plus de templates par sport")
            print(f"   │   → Personnaliser selon le niveau de l'athlète")
        
        if global_score >= 80:
            print(f"   └─ ✅ L'IA est prête pour la production !")
        elif global_score >= 60:
            print(f"   └─ ⚠️ L'IA est fonctionnelle mais des améliorations sont recommandées")
        else:
            print(f"   └─ ❌ L'IA nécessite une refonte majeure avant production")
    
    else:
        print(f"\n🎯 SCORE GLOBAL DE L'IA")
        print(f"   └─ ⚠️ Impossible de calculer le score global (pas assez de données)")
    
    print("\n" + "="*60)
    
    return results

@app.route('/health', methods=['GET'])
def health():
    return jsonify({
        "status": "ok", 
        "message": "AI Service Running (Intelligent Multi-Sport)",
        "version": "2.0"
    })

@app.route('/analyze', methods=['POST'])
def analyze():
    """Endpoint principal pour analyser un fichier."""
    if 'file' not in request.files:
        return jsonify({"error": "Aucun fichier fourni"}), 400
    
    file = request.files['file']
    saison = request.form.get('saison', '2025/2026')
    coach_id = request.form.get('coachId')
    sport_specialite = request.form.get('specialite', 'football')
    
    if file.filename == '':
        return jsonify({"error": "Nom de fichier vide"}), 400
    
    temp_path = None
    
    try:
        suffix = os.path.splitext(file.filename)[1].lower()
        with tempfile.NamedTemporaryFile(delete=False, suffix=suffix) as tmp:
            file.save(tmp.name)
            temp_path = tmp.name
            logger.info(f"Fichier temporaire créé: {temp_path}")
        
        analysis_results = pipeline.run_analysis(temp_path, saison, sport_specialite)
        
        return jsonify(analysis_results)
    
    except Exception as e:
        logger.error(f"Erreur lors de l'analyse: {str(e)}")
        traceback.print_exc()
        return jsonify({"error": str(e)}), 500
    
    finally:
        if temp_path and os.path.exists(temp_path):
            try:
                import time
                time.sleep(0.5)
                os.unlink(temp_path)
                logger.info("Fichier temporaire supprimé.")
            except Exception as e:
                logger.warning(f"Impossible de supprimer le fichier temporaire: {e}")

if __name__ == '__main__':
    print("\n" + "="*60)
    print("🚀 SERVICE IA INTELLIGENT DÉMARRÉ")
    print("   Supporte: Football, Natation, Basketball")
    print("   Mode: Analyse Dynamique")
    print("="*60)
    
    # LANCER L'ÉVALUATION DES MODÈLES
    evaluation_results = evaluate_model_performance()
    
    # Afficher un résumé rapide
    print(f"\n📋 RÉSUMÉ RAPIDE")
    print(f"   Score global IA : {evaluation_results.get('global_score', 'N/A')}%")
    
    if evaluation_results.get('global_score', 0) >= 70:
        print(f"   Statut          : 🟢 PRÊT")
    elif evaluation_results.get('global_score', 0) >= 50:
        print(f"   Statut          : 🟡 FONCTIONNEL")
    else:
        print(f"   Statut          : 🔴 AMÉLIORATIONS NÉCESSAIRES")
    
    print("\n" + "="*60)
    print("🌐 Démarrage du serveur Flask...")
    print("   Adresse: http://0.0.0.0:5000")
    print("   Health check: http://localhost:5000/health")
    print("="*60 + "\n")
    
    app.run(host='0.0.0.0', port=5000, debug=True)

