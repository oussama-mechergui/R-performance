// In athlete.model.ts
import { User } from './user.model';
import { Coach } from './coach.model';

export interface Athlete extends User {
  specialiteAthlete: string;
  codeAthlete?: number;
  coachId?: string; // New field for assigned coach
  assignedCoach?: Coach; // Optional for UI display
}