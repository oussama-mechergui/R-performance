export interface AnalyseIA {
  id?: string;
  dateAnalyse: Date;
  typeAnalyse: string; // "EQUIPE" ou "INDIVIDUEL"
  graphiques: Record<string, string>; // nom -> base64
  statistiques?: Record<string, any>;
  saison: string;
  athlete?: any;
  dashboard?: any;
}