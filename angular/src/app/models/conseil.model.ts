import { Athlete } from './athlete.model';
import { StaffMedical } from './staff-medical.model';

export interface Conseil {
  idConseil?: string;
  list: string[]; // [categorie, conseil, priorite]
  athlete?: Athlete;
  dateConseil?: Date | string;
  staffMedical?: StaffMedical;
}