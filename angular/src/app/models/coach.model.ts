import { User } from './user.model';

export interface Coach extends User {
  specialiteCoach: string;
}
