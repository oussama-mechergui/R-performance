// src/app/models/seance.model.ts
import { Athlete } from './athlete.model';
import { Coach } from './coach.model';

export interface Seance {
  idSeanceEntrainement?: string;
  titre: string;
  date: Date;
  heure: string;
  duree: number;
  intensite: number;
  typeSeance: string;
  exercices: string[];
  notes: string;
  completed?: boolean;
  coach?: Coach;
  athletes?: Athlete[];
}