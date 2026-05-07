# statistics_generator.py - Version corrigée

import matplotlib
matplotlib.use('Agg')
import matplotlib.pyplot as plt
import numpy as np
import pandas as pd
import io
import base64
from collections import Counter
import logging

logger = logging.getLogger(__name__)

class StatisticsGenerator:
    """Générateur de graphiques statistiques avancés"""
    
    @staticmethod
    def generate_all_charts(athletes_data, sport_specialite='football'):
        """
        Génère tous les graphiques pour le rapport avec adaptation au sport.
        Retourne des images base64
        """
        charts = {}
        
        try:
            # Convertir en DataFrame
            df = StatisticsGenerator._to_dataframe(athletes_data)
            
            if df.empty or len(df) < 2:
                return {"info": "Pas assez de données"}
            
            # Graphiques généraux
            charts['imc_distribution'] = StatisticsGenerator._plot_imc_distribution(df)
            charts['age_distribution'] = StatisticsGenerator._plot_age_distribution(df)
            
            # Graphiques spécifiques au sport
            if sport_specialite == 'football':
                charts['vma_distribution'] = StatisticsGenerator._plot_vma_distribution(df)
                charts['vo2max_distribution'] = StatisticsGenerator._plot_vo2max_distribution(df)
            elif sport_specialite == 'basketball':
                charts['per_distribution'] = StatisticsGenerator._plot_per_distribution(df)
            elif sport_specialite == 'natation':
                charts['vo2max_distribution'] = StatisticsGenerator._plot_vo2max_distribution(df)
                charts['volume_distribution'] = StatisticsGenerator._plot_volume_distribution(df)
            
        except Exception as e:
            logger.error(f"Erreur génération graphiques: {e}")
            charts = {"error": str(e)}
        
        return charts
    
    @staticmethod
    def _to_dataframe(athletes_data):
        """Convertit en DataFrame pandas"""
        rows = []
        for athlete in athletes_data:
            row = {
                'licence': athlete.get('licence', ''),
                'nom': athlete.get('nomComplet', ''),
                'age': athlete.get('age', 0),
                'categorie': athlete.get('categorie', ''),
                'poste': athlete.get('poste', ''),
                'taille': athlete.get('taille', 0),
                'poids': athlete.get('poids', 0),
                'distance': athlete.get('distanceYoYo', 0),
                'imc': athlete.get('imc', 0),
                'mg': athlete.get('pourcentage_mg', 0),
                'vma': athlete.get('vma', 0),
                'vo2max': athlete.get('vo2max', 0),
                'per': athlete.get('per', 0),
                'volume_km': athlete.get('volume_km_semaine', 0)
            }
            rows.append(row)
        
        return pd.DataFrame(rows)
    
    @staticmethod
    def _fig_to_base64(fig):
        """Convertit figure matplotlib en base64"""
        buf = io.BytesIO()
        fig.savefig(buf, format='png', dpi=100, bbox_inches='tight')
        buf.seek(0)
        img_base64 = base64.b64encode(buf.getvalue()).decode('utf-8')
        plt.close(fig)
        return img_base64
    
    @staticmethod
    def _plot_imc_distribution(df):
        """Histogramme distribution IMC"""
        fig, ax = plt.subplots(figsize=(10, 6))
        
        df_valid = df[df['imc'] > 0]
        
        if len(df_valid) == 0:
            ax.text(0.5, 0.5, 'Pas de données IMC', ha='center', va='center')
            plt.tight_layout()
            return StatisticsGenerator._fig_to_base64(fig)
        
        bins = [0, 18.5, 25, 30, 50]
        labels = ['Maigreur', 'Normal', 'Surpoids', 'Obésité']
        
        df_valid = df_valid.copy()
        df_valid['imc_cat'] = pd.cut(df_valid['imc'], bins=bins, labels=labels)
        
        colors = ['#f59e0b', '#10b981', '#f97316', '#ef4444']
        
        counts = df_valid['imc_cat'].value_counts()
        bars = ax.bar(range(len(counts)), counts.values, color=colors[:len(counts)])
        ax.set_xticks(range(len(counts)))
        ax.set_xticklabels(counts.index)
        
        ax.set_title('Distribution des IMC', fontsize=16, fontweight='bold')
        ax.set_xlabel('Catégorie IMC', fontsize=12)
        ax.set_ylabel("Nombre d'athlètes", fontsize=12)
        
        for i, bar in enumerate(bars):
            height = bar.get_height()
            ax.text(bar.get_x() + bar.get_width()/2., height + 0.1,
                   f'{int(height)}', ha='center', va='bottom', fontsize=11)
        
        plt.tight_layout()
        return StatisticsGenerator._fig_to_base64(fig)
    
    @staticmethod
    def _plot_imc_by_position(df):
        """Boxplot IMC par poste"""
        fig, ax = plt.subplots(figsize=(12, 6))
        
        df_valid = df[(df['imc'] > 0) & (df['poste'].notna()) & (df['poste'] != '')]
        
        if len(df_valid) == 0:
            ax.text(0.5, 0.5, 'Pas assez de données', ha='center', va='center')
            plt.tight_layout()
            return StatisticsGenerator._fig_to_base64(fig)
        
        def simplify_position(poste):
            poste_lower = str(poste).lower()
            if 'gardien' in poste_lower:
                return 'Gardien'
            elif any(x in poste_lower for x in ['défenseur', 'defenseur', 'axial', 'latéral', 'lateral']):
                return 'Défenseur'
            elif 'milieu' in poste_lower:
                return 'Milieu'
            elif any(x in poste_lower for x in ['attaquant', 'ailier']):
                return 'Attaquant'
            else:
                return 'Autre'
        
        df_valid = df_valid.copy()
        df_valid['poste_simple'] = df_valid['poste'].apply(simplify_position)
        
        positions = df_valid['poste_simple'].unique()
        data_to_plot = [df_valid[df_valid['poste_simple'] == pos]['imc'].values for pos in positions]
        
        bp = ax.boxplot(data_to_plot, labels=positions, patch_artist=True)
        
        colors = ['#667eea', '#10b981', '#f59e0b', '#ef4444', '#8b5cf6']
        for patch, color in zip(bp['boxes'], colors[:len(positions)]):
            patch.set_facecolor(color)
        
        ax.set_title('IMC par poste', fontsize=16, fontweight='bold')
        ax.set_xlabel('Poste', fontsize=12)
        ax.set_ylabel('IMC', fontsize=12)
        
        ax.axhline(y=25, color='red', linestyle='--', alpha=0.5, label='Surpoids')
        ax.axhline(y=18.5, color='green', linestyle='--', alpha=0.5, label='Maigreur')
        ax.legend()
        
        plt.tight_layout()
        return StatisticsGenerator._fig_to_base64(fig)
    
    @staticmethod
    def _plot_correlation(df):
        """Nuage de points taille/poids"""
        fig, ax = plt.subplots(figsize=(10, 8))
        
        df_valid = df[(df['taille'] > 0) & (df['poids'] > 0)]
        
        if len(df_valid) < 2:
            ax.text(0.5, 0.5, 'Pas assez de données', ha='center', va='center')
            plt.tight_layout()
            return StatisticsGenerator._fig_to_base64(fig)
        
        scatter = ax.scatter(df_valid['taille'], df_valid['poids'], 
                           c=df_valid['age'], cmap='viridis', s=100, alpha=0.7)
        
        try:
            z = np.polyfit(df_valid['taille'], df_valid['poids'], 1)
            p = np.poly1d(z)
            ax.plot(df_valid['taille'], p(df_valid['taille']), "r--", alpha=0.8, label='Tendance')
        except:
            pass
        
        ax.set_title('Corrélation Taille / Poids', fontsize=16, fontweight='bold')
        ax.set_xlabel('Taille (m)', fontsize=12)
        ax.set_ylabel('Poids (kg)', fontsize=12)
        
        cbar = plt.colorbar(scatter, ax=ax)
        cbar.set_label('Âge', fontsize=11)
        
        ax.legend()
        
        plt.tight_layout()
        return StatisticsGenerator._fig_to_base64(fig)
    
    @staticmethod
    def _plot_age_distribution(df):
        """Distribution des âges"""
        fig, ax = plt.subplots(figsize=(10, 6))
        
        df_valid = df[df['age'] > 0]
        
        if len(df_valid) == 0:
            ax.text(0.5, 0.5, 'Pas de données âge', ha='center', va='center')
            plt.tight_layout()
            return StatisticsGenerator._fig_to_base64(fig)
        
        ax.hist(df_valid['age'], bins=10, edgecolor='black', alpha=0.7, color='#667eea')
        
        ax.set_title('Distribution des âges', fontsize=16, fontweight='bold')
        ax.set_xlabel('Âge (ans)', fontsize=12)
        ax.set_ylabel("Nombre d'athlètes", fontsize=12)
        
        mean_age = df_valid['age'].mean()
        ax.axvline(mean_age, color='red', linestyle='--', label=f'Moyenne: {mean_age:.1f} ans')
        ax.legend()
        
        plt.tight_layout()
        return StatisticsGenerator._fig_to_base64(fig)
    
    @staticmethod
    def _plot_vma_distribution(df):
        """Histogramme distribution VMA."""
        fig, ax = plt.subplots(figsize=(10, 6))
        vma_valid = df[df['vma'] > 0]['vma']
        
        if len(vma_valid) == 0:
            ax.text(0.5, 0.5, 'Pas de données VMA', ha='center', va='center')
        else:
            ax.hist(vma_valid, bins=10, edgecolor='black', alpha=0.7, color='#10b981')
            ax.set_title('Distribution des VMA', fontsize=16, fontweight='bold')
            ax.set_xlabel('VMA (km/h)', fontsize=12)
            ax.set_ylabel("Nombre d'athlètes", fontsize=12)
        
        plt.tight_layout()
        return StatisticsGenerator._fig_to_base64(fig)
    
    @staticmethod
    def _plot_vo2max_distribution(df):
        """Histogramme distribution VO2max."""
        fig, ax = plt.subplots(figsize=(10, 6))
        vo2max_valid = df[df['vo2max'] > 0]['vo2max']
        
        if len(vo2max_valid) == 0:
            ax.text(0.5, 0.5, 'Pas de données VO2max', ha='center', va='center')
        else:
            ax.hist(vo2max_valid, bins=10, edgecolor='black', alpha=0.7, color='#8b5cf6')
            ax.set_title('Distribution des VO2max', fontsize=16, fontweight='bold')
            ax.set_xlabel('VO2max (ml/kg/min)', fontsize=12)
            ax.set_ylabel("Nombre d'athlètes", fontsize=12)
        
        plt.tight_layout()
        return StatisticsGenerator._fig_to_base64(fig)
    
    @staticmethod
    def _plot_per_distribution(df):
        """Histogramme distribution PER."""
        fig, ax = plt.subplots(figsize=(10, 6))
        per_valid = df[df['per'] > 0]['per']
        
        if len(per_valid) == 0:
            ax.text(0.5, 0.5, 'Pas de données PER', ha='center', va='center')
        else:
            ax.hist(per_valid, bins=10, edgecolor='black', alpha=0.7, color='#f59e0b')
            ax.set_title('Distribution des Player Efficiency Rating', fontsize=16, fontweight='bold')
            ax.set_xlabel('PER', fontsize=12)
            ax.set_ylabel("Nombre d'athlètes", fontsize=12)
        
        plt.tight_layout()
        return StatisticsGenerator._fig_to_base64(fig)
    
    @staticmethod
    def _plot_volume_distribution(df):
        """Histogramme distribution volume d'entraînement."""
        fig, ax = plt.subplots(figsize=(10, 6))
        volume_valid = df[df['volume_km'] > 0]['volume_km']
        
        if len(volume_valid) == 0:
            ax.text(0.5, 0.5, 'Pas de données volume', ha='center', va='center')
        else:
            ax.hist(volume_valid, bins=10, edgecolor='black', alpha=0.7, color='#3b82f6')
            ax.set_title('Distribution des volumes d\'entraînement', fontsize=16, fontweight='bold')
            ax.set_xlabel('Volume (km/semaine)', fontsize=12)
            ax.set_ylabel("Nombre d'athlètes", fontsize=12)
        
        plt.tight_layout()
        return StatisticsGenerator._fig_to_base64(fig)