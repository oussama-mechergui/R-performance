# data_processor.py - Version complète avec toutes les méthodes

import pandas as pd
import numpy as np
import json
import re
import os
import csv
from datetime import datetime
import logging

logger = logging.getLogger(__name__)

class DataProcessor:
    """Processeur de données intelligent avec détection de colonnes et de format."""
    
    # Mapping des mots-clés pour trouver les bonnes colonnes
    COLUMN_MAPPING = {
        'licence': ['licence', 'codeathlete', 'code_licence', 'id', 'numéro', 'code'],
        'nom': ['nomcomplet', 'nom', 'nom & prénom', 'nom et prénom', 'athlete'],
        'prenom': ['prenom', 'prénom', 'firstname'],
        'date_naissance': ['date_naissance', 'datenaissance', 'naissance', 'birth'],
        'age': ['age', 'âge'],
        'taille': ['taille', 'height', 'taille (m)', 'taille_cm'],
        'poids': ['poids', 'weight', 'poids (kg)', 'poids_kg'],
        'poste': ['poste', 'position'],
        'categorie': ['categorie', 'category', 'catégorie'],
        'distance': ['distance', 'yoyo', 'distance_yo_yo', 'distance_nage'],
        'plis': ['pli', 'plis', 'p1', 'p2', 'p3', 'p4'],
        'mensurations': ['t.', 'tour', 'circumference']
    }
    
    @staticmethod
    def process_file(file_path):
        """Traite n'importe quel fichier et extrait les données."""
        extension = os.path.splitext(file_path)[1].lower()
        logger.info(f"Traitement du fichier: {os.path.basename(file_path)} (extension: {extension})")
        
        if extension in ['.xlsx', '.xls', '.ods']:
            return DataProcessor._process_excel(file_path)
        elif extension == '.csv':
            return DataProcessor._process_csv(file_path)
        elif extension == '.json':
            return DataProcessor._process_json(file_path)
        else:
            return DataProcessor._process_text(file_path)
    
    @staticmethod
    def _process_excel(file_path):
        """Traite fichier Excel."""
        try:
            xl = pd.ExcelFile(file_path)
            for sheet in xl.sheet_names:
                df = pd.read_excel(file_path, sheet_name=sheet, nrows=5)
                cols_lower = [str(col).lower() for col in df.columns]
                if any(lic_kw in str(cols_lower) for lic_kw in DataProcessor.COLUMN_MAPPING['licence']):
                    logger.info(f"Feuille pertinente trouvée: '{sheet}'")
                    df_full = pd.read_excel(file_path, sheet_name=sheet)
                    return DataProcessor._df_to_athletes(df_full)
            
            logger.info(f"Aucune feuille pertinente, utilisation de la première: '{xl.sheet_names[0]}'")
            df = pd.read_excel(file_path, sheet_name=xl.sheet_names[0])
            return DataProcessor._df_to_athletes(df)
            
        except Exception as e:
            logger.error(f"Erreur lecture Excel: {e}")
            return []
    
    @staticmethod
    def _process_csv(file_path):
        """Traite fichier CSV."""
        try:
            df = pd.read_csv(file_path)
            return DataProcessor._df_to_athletes(df)
        except Exception as e:
            logger.error(f"Erreur lecture CSV: {e}")
            return []
    
    @staticmethod
    def _process_json(file_path):
        """Traite fichier JSON."""
        try:
            with open(file_path, 'r', encoding='utf-8') as f:
                data = json.load(f)
            
            athletes = []
            
            # Si c'est une liste directe d'athlètes
            if isinstance(data, list):
                for item in data:
                    athlete = DataProcessor._dict_to_athlete(item)
                    if athlete.get('licence'):
                        athletes.append(athlete)
            
            # Si c'est un objet avec une clé 'athletes'
            elif isinstance(data, dict):
                if 'athletes' in data and isinstance(data['athletes'], list):
                    for item in data['athletes']:
                        athlete = DataProcessor._dict_to_athlete(item)
                        if athlete.get('licence'):
                            athletes.append(athlete)
                else:
                    # Un seul athlète
                    athlete = DataProcessor._dict_to_athlete(data)
                    if athlete.get('licence'):
                        athletes.append(athlete)
            
            logger.info(f"✅ {len(athletes)} athlète(s) trouvé(s) dans JSON")
            return athletes
            
        except Exception as e:
            logger.error(f"Erreur lecture JSON: {e}")
            return []
    
    @staticmethod
    def _process_text(file_path):
        """Traite fichier texte."""
        try:
            with open(file_path, 'r', encoding='utf-8') as f:
                text = f.read()
            return DataProcessor._parse_text(text)
        except Exception as e:
            logger.error(f"Erreur lecture TXT: {e}")
            return []
    
    @staticmethod
    def _parse_text(text):
        """Parse le texte pour trouver des données d'athlètes."""
        athletes = []
        patterns = {
            'licence': r'(licence|code|numéro)[\s:]*(\d+)',
            'nom': r'(nom|prénom|name)[\s:]*([A-Za-z\s\-éèêëàâîïôûç]+)',
            'age': r'(âge|age)[\s:]*(\d+)',
            'taille': r'(taille|height|size)[\s:]*(\d+[.,]?\d*)\s*(m|cm)?',
            'poids': r'(poids|weight)[\s:]*(\d+[.,]?\d*)\s*(kg)?',
        }
        
        matches = {}
        for key, pattern in patterns.items():
            found = re.findall(pattern, text, re.IGNORECASE)
            if found:
                matches[key] = found[0]
        
        if matches.get('licence'):
            athlete = {
                "licence": matches.get('licence')[1] if len(matches.get('licence')) > 1 else "",
                "nomComplet": matches.get('nom')[1] if matches.get('nom') else "",
                "dateNaissance": "",
                "age": int(matches.get('age')[1]) if matches.get('age') else 25,
                "categorie": "",
                "poste": "",
                "taille": float(matches.get('taille')[1].replace(',', '.')) if matches.get('taille') else 0,
                "poids": float(matches.get('poids')[1].replace(',', '.')) if matches.get('poids') else 0,
                "plis": [0, 0, 0, 0],
                "mensurations": [0, 0, 0, 0, 0, 0],
                "distanceYoYo": 0,
                "saison": "2025/2026"
            }
            athletes.append(athlete)
        
        return athletes
    
    @staticmethod
    def _df_to_athletes(df):
        """Convertit DataFrame en liste d'athlètes."""
        athletes = []
        df.columns = [str(col).strip().lower() for col in df.columns]
        
        # Trouver les colonnes pertinentes
        col_licence = DataProcessor._find_column(df.columns, 'licence')
        col_nom = DataProcessor._find_column(df.columns, 'nom')
        col_prenom = DataProcessor._find_column(df.columns, 'prenom')
        col_taille = DataProcessor._find_column(df.columns, 'taille')
        col_poids = DataProcessor._find_column(df.columns, 'poids')
        col_poste = DataProcessor._find_column(df.columns, 'poste')
        col_categorie = DataProcessor._find_column(df.columns, 'categorie')
        col_distance = DataProcessor._find_column(df.columns, 'distance')
        col_age = DataProcessor._find_column(df.columns, 'age')
        
        for idx, row in df.iterrows():
            licence = row[col_licence] if col_licence else None
            if pd.isna(licence):
                continue
            
            nom_complet = row[col_nom] if col_nom else ''
            prenom = row[col_prenom] if col_prenom else ''
            if nom_complet and prenom:
                nom_complet = f"{prenom} {nom_complet}".strip()
            
            # Récupérer la date de naissance
            date_naissance = ""
            col_date = DataProcessor._find_column(df.columns, 'date_naissance')
            if col_date:
                date_naissance = str(row[col_date]) if not pd.isna(row[col_date]) else ""
            
            athlete = {
                "licence": str(licence),
                "nomComplet": nom_complet,
                "dateNaissance": date_naissance,
                "age": DataProcessor._safe_int(row[col_age]) if col_age else 0,
                "categorie": row[col_categorie] if col_categorie else '',
                "poste": row[col_poste] if col_poste else '',
                "taille": DataProcessor._safe_float(row[col_taille]) if col_taille else 0,
                "poids": DataProcessor._safe_float(row[col_poids]) if col_poids else 0,
                "plis": [0, 0, 0, 0],
                "mensurations": [0, 0, 0, 0, 0, 0],
                "distanceYoYo": DataProcessor._safe_float(row[col_distance]) if col_distance else 0,
                "saison": "2025/2026"
            }
            
            # Chercher les plis
            plis_cols = [c for c in df.columns if any(p in c for p in ['pli', 'plis', 'supra', 'biceps', 'triceps', 'sous'])]
            if len(plis_cols) >= 4:
                athlete['plis'] = [DataProcessor._safe_float(row[c]) for c in plis_cols[:4]]
            
            athletes.append(athlete)
        
        logger.info(f"✅ {len(athletes)} athlète(s) extrait(s) du fichier")
        return athletes
    
    
    @staticmethod
    def _dict_to_athlete(data):
        """Convertit un dictionnaire en format standard athlète."""
        
        def get_value(keys, default=None):
            for key in keys:
                if key in data and data[key] is not None:
                    return data[key]
            return default
        
        def get_number(keys, default=0):
            val = get_value(keys, default)
            try:
                return float(val) if val not in [None, ""] else default
            except:
                return default
        
        licence = get_value(['code_licence', 'licence', 'codeAthlete', 'code'], '')
        if not licence:
            licence = get_value(['code_licence'], '')
        
        nom = get_value(['nom', 'nomComplet'], '')
        prenom = get_value(['prenom', 'prénom'], '')
        if prenom and nom:
            nom_complet = f"{prenom} {nom}".strip()
        else:
            nom_complet = nom
        
        taille = get_number(['taille', 'height', 'taille_cm'], 0)
        if taille > 3:
            taille = taille / 100
        
        # ========== LIRE PLIS ET MENSURATIONS ==========
        plis = data.get('plis', [0, 0, 0, 0])
        if isinstance(plis, list) and len(plis) >= 4:
            plis = plis[:4]
        elif not isinstance(plis, list):
            plis = [0, 0, 0, 0]
        
        mensurations = data.get('mensurations', [0, 0, 0, 0, 0, 0])
        if isinstance(mensurations, list) and len(mensurations) >= 6:
            mensurations = mensurations[:6]
        elif not isinstance(mensurations, list):
            mensurations = [0, 0, 0, 0, 0, 0]
        
        athlete = {
            "licence": str(licence),
            "nomComplet": nom_complet,
            "dateNaissance": get_value(['date_naissance', 'datenaissance', 'birth'], ''),
            "age": get_number(['age', 'âge'], 25),
            "categorie": get_value(['categorie', 'category', 'catégorie'], ''),
            "poste": get_value(['poste', 'position'], ''),
            "taille": taille,
            "poids": get_number(['poids', 'weight', 'poids_kg'], 0),
            "plis": plis,
            "mensurations": mensurations,
            "distanceYoYo": get_number(['distance', 'distanceYoYo', 'distance_yo_yo'], 0),
            "saison": get_value(['saison', 'season'], '2025/2026'),
            "sexe": get_value(['sexe', 'gender'], 'M'),
            "niveau": get_value(['niveau', 'level'], 'amateur')
        }
        
        # ========== DONNÉES SPÉCIFIQUES BASKETBALL ==========
        # Lire les statistiques
        if 'statistiques' in data:
            stats = data['statistiques']
            athlete['points_par_match'] = get_number(['points_par_match'], 0)
            athlete['rebonds_par_match'] = get_number(['rebonds_par_match'], 0)
            athlete['passes_par_match'] = get_number(['passes_par_match'], 0)
            athlete['interceptions_par_match'] = get_number(['interceptions_par_match'], 0)
            athlete['contres_par_match'] = get_number(['contres_par_match'], 0)
            
            # Si les valeurs sont dans l'objet statistiques
            if stats.get('points_par_match', 0) > 0:
                athlete['points_par_match'] = float(stats.get('points_par_match', 0))
                athlete['rebonds_par_match'] = float(stats.get('rebonds_par_match', 0))
                athlete['passes_par_match'] = float(stats.get('passes_par_match', 0))
                athlete['interceptions_par_match'] = float(stats.get('interceptions_par_match', 0))
                athlete['contres_par_match'] = float(stats.get('contres_par_match', 0))
        
        # Lire les performances
        if 'performances' in data:
            perfs = data['performances']
            athlete['matchs_joues'] = perfs.get('matchs_joues', 0)
            athlete['temps_moyen_minutes'] = float(perfs.get('temps_moyen_minutes', 0))
            athlete['MVP'] = perfs.get('MVP', 0)
        
        # Lire les données médicales
        if 'medical' in data:
            athlete['blessures'] = data['medical'].get('blessures', [])
            athlete['aptitude'] = data['medical'].get('aptitude', True)
        
        # Données d'entraînement
        if 'entrainement' in data:
            athlete['entrainement'] = data['entrainement']
        
        # Log pour déboguer
        logger.info(f"Données extraites pour {nom_complet}: points={athlete.get('points_par_match', 0)}, matchs_joues={athlete.get('matchs_joues', 0)}")
        
        return athlete

    @staticmethod
    def _find_column(columns, key):
        """Trouve la meilleure colonne correspondant à un type de données."""
        keywords = DataProcessor.COLUMN_MAPPING.get(key, [key])
        for col in columns:
            if any(kw in col for kw in keywords):
                return col
        return None
    
    @staticmethod
    def _safe_float(value):
        """Convertit une valeur en float de manière sécurisée."""
        try:
            if pd.isna(value):
                return 0
            if isinstance(value, (int, float)):
                return float(value)
            return float(str(value).replace(',', '.'))
        except:
            return 0
    
    @staticmethod
    def _safe_int(value):
        """Convertit une valeur en int de manière sécurisée."""
        try:
            if pd.isna(value):
                return 0
            return int(float(str(value).replace(',', '.')))
        except:
            return 0
    
    @staticmethod
    def detect_sport_from_data(df):
        """Détecte le sport à partir des colonnes du DataFrame."""
        cols_lower = [str(col).lower() for col in df.columns]
        cols_str = ' '.join(cols_lower)
        
        if any(word in cols_str for word in ['nage', 'temps_100m', 'meilleur_temps', 'bassin', 'coulée']):
            return 'natation'
        
        if any(word in cols_str for word in ['points_par_match', 'rebonds', 'passes', 'pivot', 'meneur']):
            return 'basketball'
        
        if any(word in cols_str for word in ['poste', 'defenseur', 'milieu', 'attaquant', 'gardien', 'yoyo', 'yo-yo']):
            return 'football'
        
        return 'football'