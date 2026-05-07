// profile.service.ts
import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import { AuthService } from './auth.service';

export interface UserProfile {
  id: string;
  nomComplet: string;
  email: string;
  motDePass?: string;
  active: boolean;
  verifie: boolean;
  role: string;
  imageUrl?: string;
  imagePublicId?: string;
  documentUrl?: string;
  documentName?: string;
  documentVerified?: boolean;
  documentUploadDate?: string;
  
  // Athlete specific
  specialiteAthlete?: string;
  codeAthlete?: number;
  coachId?: string;
  
  // Coach specific
  specialiteCoach?: string;
  
  // Staff specific
  specialiteStaff?: string;
}

@Injectable({
  providedIn: 'root'
})
export class ProfileService {
  private baseUrl = 'http://localhost:8081/pfe';

  constructor(
    private http: HttpClient,
    private authService: AuthService
  ) {}

  private getHeaders(): HttpHeaders {
    const token = this.authService.getToken();
    return new HttpHeaders({
      'Authorization': `Bearer ${token}`
    });
  }

  /**
   * Récupérer le profil de l'utilisateur connecté
   */
  getMyProfile(): Observable<UserProfile> {
    return this.http.get<UserProfile>(`${this.baseUrl}/users/me`, { headers: this.getHeaders() });
  }

  /**
   * Mettre à jour le profil de l'utilisateur connecté
   */
  updateMyProfile(data: any): Observable<any> {
    return this.http.put(`${this.baseUrl}/users/me`, data, { headers: this.getHeaders() }).pipe(
      tap((response: any) => {
        // Mettre à jour le token si l'email a changé
        if (response.user && response.user.email) {
          const currentUser = this.authService.getCurrentUser();
          if (currentUser && currentUser.email !== response.user.email) {
            // Re-login avec le nouvel email pour obtenir un nouveau token
            // Option 1: Forcer la déconnexion
            // this.authService.logout();
            // this.authService.redirectBasedOnRole(response.user);
            
            // Option 2: Mettre à jour l'utilisateur dans localStorage sans nouveau token
            // (L'utilisateur devra se reconnecter)
            console.warn('Email changed. User will need to login again.');
          }
        }
      })
    );
  }
}