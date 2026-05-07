export interface AuthResponse {
  token: string;
  type: string;
  id: string;
  nomComplet: string;
  email: string;
  role: string;
  active: boolean;
  verifie: boolean;
}