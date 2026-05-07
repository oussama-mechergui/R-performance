// athlete-dashboard.model.ts
export interface Dashboard {
  idDashboard?: string;
  licence: string;
  nomAthlete: string;
  dateNaissance?: Date;
  age: number;
  catégorie: string;
  poste: string;
  saison: string;
  niveau?: string;
  sexe?: string;
  taille?: number;
  poids?: number;
  athlete?: any;
}

// athlete-dashboard.model.ts - Mettre à jour l'interface MesureTemporelle

export interface MesureTemporelle {
  idMesure?: string;
  dateMesure: Date;
  typeMesure: string;
  poids?: number;
  taille?: number;
  imc?: number;
  pourcentageMG?: number;
  donneesSpecifiques?: {
    // Champs existants
    mens_t?: number;
    plis?: string | number[];  
    mensurations?: string | number[];  
    valeur_athlete?: number;
    pourcentage_blessure?: number;
    
    // ===== NOUVEAUX CHAMPS BASKETBALL =====
    // Pourcentages de shoot
    field_goals_percentage?: number;
    three_point_percentage?: number;
    free_throw_percentage?: number;
    
    // Métriques avancées
    true_shooting_pct?: number;
    effective_fg_pct?: number;
    
    // Rebonds
    rebound_ratio?: number;
    offensive_rebound_pct?: number;
    defensive_rebound_pct?: number;
    
    // Ratios
    assist_turnover_ratio?: number;
    
    // Statistiques par match
    steals_per_game?: number;
    blocks_per_game?: number;
    turnovers_per_game?: number;
    fouls_per_game?: number;
    
    // Scores avancés
    game_score?: number;
    per?: number;
    minutes_normalisees?: number;
    points_per_possession?: number;
    versatility_score?: number;
    performance_level?: string;
    defensive_efficiency?: number;
    added_value?: number;
    usage_rate?: number;
    
    // Statistiques avancées
    double_double?: number;
    triple_double?: number;
    efficiency_rating?: number;
    plus_minus?: number;
    win_shares?: number;
    box_plus_minus?: number;
    value_over_replacement?: number;
    
    // Scores de performance
    true_hustle_score?: number;
    clutch_performance?: number;
    consistency_score?: number;
    durability_score?: number;
    leadership_index?: number;
    experience_level?: string;
    role_efficiency?: number;
  };
  remarque?: string;
  dashboard?: Dashboard;
}

export interface Performance {
  idPerformance?: string;
  date: Date;
  vitesse: number;
  endurance: number;
  force: number;
  indicateursSpecifiques?: {
    // Football / Default
    vma?: number;
    vo2max?: number;
    distance_yo_yo?: number;
    
    // Basketball
    points_par_match?: number;
    per?: number;
    rebonds_par_match?: number;
    passes_par_match?: number;
    interceptions_par_match?: number;
    contres_par_match?: number;
    
    // Natation
    temps_100m?: number;
    volume_km_semaine?: number;
    nage?: string;
    meilleur_temps_100m?: string | number;
    meilleur_temps_200m?: string | number;
  };
  dashboard?: Dashboard;
}

export interface Conseil {
  idConseil?: string;
  list: string[]; // [categorie, conseil, priorite]
  athlete?: any;
  dateConseil?: Date | string;
  staffMedical?: any;
}

export interface AthleteDashboardData {
  athlete: any;
  dashboard: Dashboard | null;
  mesures: MesureTemporelle[];
  performances: Performance[];
  conseils: Conseil[];
  derniereMesure?: MesureTemporelle;
  dernierePerformance?: Performance;
}

export interface AnalyseResponse {
  success: boolean;
  total: number;
  saved: Array<{licence: string, nom: string, status: string}>;
  invalid: Record<string, string>;
  message?: string;
  statistiques?: {
    total_athletes: number;
    moyenne_age: number;
    age_min: number;
    age_max: number;
    moyenne_imc: number;
    moyenne_mg: number;
    repartition_postes: Record<string, number>;
    repartition_categories: Record<string, number>;
  };
  graphiques?: Record<string, string>;
}