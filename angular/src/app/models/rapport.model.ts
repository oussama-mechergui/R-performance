export interface GraphData {
  labels: string[];
  datasets: GraphDataset[];
  title?: string;
  description?: string;
}

export interface GraphDataset {
  label: string;
  data: number[];
  backgroundColor?: string | string[];
  borderColor?: string;
  fill?: boolean;
  tension?: number;
  pointRadius?: number;
  pointHoverRadius?: number;
}

export interface RadarData {
  labels: string[];
  athleteValues: number[];
  moyenneValues?: number[];
  optimalValues?: number[];
}

export interface PieData {
  labels: string[];
  data: number[];
  colors?: string[];
}

export interface Recommandation {
  categorie: string;
  description: string;
  priorite: 'haute' | 'moyenne' | 'basse';
  delai?: string;
  impact: number;
}

export interface RiskAnalysis {
  type: string;
  niveau: 'faible' | 'modéré' | 'élevé' | 'critique';
  description: string;
  probabilite: number;
  impact: string;
}

export interface Objectif {
  domaine: string;
  objectif: string;
  valeurActuelle: number;
  valeurCible: number;
  echeance?: Date;
  progression: number;
}

export interface PredictionData {
  actuel: number;
  prevu: number;
  intervalleConfiance: [number, number];
  tendance: number;
}

export interface Analyses {
  forcePoints: string[];
  axesAmelioration: string[];
  recommandations: Recommandation[];
  risques: RiskAnalysis[];
  objectifs: Objectif[];
}

export interface Prediction {
  poids: PredictionData;
  vma: PredictionData;
  risqueBlessure: number;
  formePrevue: number;
  datePicForme?: Date;
}

// rapport.model.ts - Ajouter ces propriétés manquantes
export interface Graphiques {
  evolutionPoids?: GraphData;
  evolutionIMC?: GraphData;
  evolutionMG?: GraphData;
  evolutionBlessure?: GraphData;
  evolutionVMA?: GraphData;
  evolutionVO2max?: GraphData;
  evolutionValeurAthlete?: GraphData;
  evolutionPlis?: GraphData;           // ADD THIS
  evolutionMensurations?: GraphData;   // ADD THIS
  // Basketball charts
  basketballShooting?: GraphData;
  basketballAdvancedMetrics?: GraphData;
  basketballPerGameStats?: GraphData;
  
  performancesRadar?: RadarData;
  distributionMesures?: PieData;
}

export interface Rapport {
  idRapport?: string;
  dateGeneration: Date;
  typeRapport: string;
  titre: string;
  cheminFichier?: string;
  
  resumeAthlete?: {
    [key: string]: any;
    nomComplet: string;
    age: number;
    poste: string;
    categorie: string;
    licence: string;
    saison: string;
    specialite?: string;
    coach?: string;
  };
  
  dernieresMesures?: Array<{
    date: string;
    type: string;
    poids?: number;
    taille?: number;
    imc?: number;
    pourcentageMG?: number;
    donneesSpecifiques?: any;
    remarque?: string;
  }>;
  
  dernieresPerformances?: Array<{
    date: string;
    vitesse: number;
    endurance: number;
    force: number;
    indicateursSpecifiques?: {
      vma?: number;
      vo2max?: number;
      distance_yo_yo?: number;
    };
  }>;
  
  conseilsActifs?: Array<{
    categorie: string;
    conseil: string;
    priorite: string;
  }>;
  

  
  statistiquesGlobales?: {
    nombreMesures: number;
    nombrePerformances: number;
    nombreConseils: number;
    moyennePoids: number;
    moyenneIMC: number;
    moyenneMG: number;
    moyenneVMA: number;
    moyenneVO2max: number;
    moyenneValeurAthlete?: number;  // Ajouter
    moyenneBlessure?: number;       // Ajouter
    poidsMin: number;
    poidsMax: number;
    imcMin: number;
    imcMax: number;
    progressionPoids?: number;
    progressionIMC?: number;
    progressionMG?: number;
    progressionVMA?: number;
    progressionVO2max?: number;
  };
  
  graphiques?: Graphiques;
  analyses?: Analyses;
  prediction?: Prediction;
  
  dateDebut: Date;
  dateFin: Date;
  saison?: string;
  
  athlete?: any;
  dashboard?: any;
}