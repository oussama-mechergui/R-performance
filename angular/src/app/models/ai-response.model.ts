export interface AiAthlete {
  licence: string;
  nomComplet: string;
  dateNaissance?: string;
  age?: number;
  categorie?: string;
  poste?: string;
  taille?: number;
  poids?: number;
  plis?: number[];
  mensurations?: number[];
  distanceYoYo?: number;
  saison?: string;
  
  dashboard?: {
    licence: string;
    nomAthlete: string;
    dateNaissance?: string;
    age?: number;
    catégorie?: string;
    poste?: string;
    saison: string;
  };
  
  mesure?: {
    dateMesure: string;
    typeMesure: string;
    poids?: number;
    taille?: number;
    imc?: number;
    pourcentageMG?: number;
    donneesSpecifiques?: {
      mens_t?: number;
      plis?: string;
      mensurations?: string;
    };
  };
  
  performance?: {
    date: string;
    vitesse: number;
    endurance: number;
    force: number;
    indicateursSpecifiques?: {
      vma?: number;
      vo2max?: number;
      distance_yo_yo?: number;
    };
  };
  
  conseils?: AiConseil[];
}

export interface AiConseil {
  categorie: string;
  conseil: string;
  priorite: string;
}

export interface AiResponse {
  success: boolean;
  total: number;
  athletes: AiAthlete[];
}

export interface SaveResult {
  licence: string;
  nom: string;
  status: string;
}

export interface FinalResponse {
  success: boolean;
  total: number;
  saved: SaveResult[];
  invalid: Record<string, string>;
}