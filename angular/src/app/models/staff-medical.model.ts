import { User } from './user.model';

export interface StaffMedical extends User {
  specialiteStaff: string;
}
