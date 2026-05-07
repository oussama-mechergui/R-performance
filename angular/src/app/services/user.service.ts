import { Injectable } from '@angular/core';
import { HttpClient, HttpParams, HttpHeaders } from '@angular/common/http';
import { Observable, BehaviorSubject } from 'rxjs';
import { tap } from 'rxjs/operators';

import { Athlete } from '../models/athlete.model';
import { Coach } from '../models/coach.model';
import { StaffMedical } from '../models/staff-medical.model';
import { Admin } from '../models/admin.model';
import { User } from '../models/user.model';
import { AuthResponse } from '../models/auth-response.model';
import { Seance } from '../models/seance.model';

@Injectable({
  providedIn: 'root'
})
export class UserService {

  private baseUrl = 'http://localhost:8081/pfe';
  private currentUserSubject: BehaviorSubject<any>;
  public currentUser: Observable<any>;

  constructor(private http: HttpClient) {
    this.currentUserSubject = new BehaviorSubject<any>(JSON.parse(localStorage.getItem('user') || 'null'));
    this.currentUser = this.currentUserSubject.asObservable();
  }

  public get currentUserValue(): any {
    return this.currentUserSubject.value;
  }

  // ================= AUTH =================
  login(email: string, password: string): Observable<AuthResponse> {
    const loginData = {
      email: email,
      password: password || ''
    };
    
    return this.http.post<AuthResponse>(`${this.baseUrl}/auth/login`, loginData).pipe(
      tap(response => {
        if (response && response.token) {
          localStorage.setItem('token', response.token);
          localStorage.setItem('user', JSON.stringify(response));
          this.currentUserSubject.next(response);
        }
      })
    );
  }

  logout() {
    localStorage.removeItem('token');
    localStorage.removeItem('user');
    localStorage.removeItem('pendingUser');
    localStorage.removeItem('verificationEmail');
    localStorage.removeItem('verificationMode');
    this.currentUserSubject.next(null);
  }

  getToken(): string | null {
    return localStorage.getItem('token');
  }

  isLoggedIn(): boolean {
    return !!this.getToken();
  }

  // ================= REGISTRATION (PUBLIC ENDPOINTS) =================
  
  addAthlete(data: Athlete): Observable<any> {
    return this.http.post<any>(`${this.baseUrl}/athletes/addAthlete`, data);
  }

  addCoach(data: Coach): Observable<any> {
    return this.http.post<any>(`${this.baseUrl}/coaches/addCoach`, data);
  }

  addStaff(data: StaffMedical): Observable<any> {
    return this.http.post<any>(`${this.baseUrl}/staff-medical/addStaff`, data);
  }

  addAdmin(data: Admin): Observable<any> {
    return this.http.post<any>(`${this.baseUrl}/admins/addAdmin`, data);
  }

  // ================= ATHLETE (AUTHENTICATED) =================
  
  updateAthlete(id: string, data: Athlete): Observable<Athlete> {
    const headers = this.getHeaders();
    return this.http.put<Athlete>(`${this.baseUrl}/athletes/${id}/update`, data, { headers });
  }

  getAthleteProfile(id: string): Observable<Athlete> {
    const headers = this.getHeaders();
    return this.http.get<Athlete>(`${this.baseUrl}/athletes/${id}/details`, { headers });
  }

  getAthleteSeances(id: string): Observable<any[]> {
    const headers = this.getHeaders();
    return this.http.get<any[]>(`${this.baseUrl}/athletes/${id}/seances`, { headers });
  }

  getAthleteConseils(id: string): Observable<any[]> {
    const headers = this.getHeaders();
    return this.http.get<any[]>(`${this.baseUrl}/athletes/${id}/conseils`, { headers });
  }

  // ================= COACH (AUTHENTICATED) =================
  
  updateCoach(id: string, data: Coach): Observable<Coach> {
    const headers = this.getHeaders();
    return this.http.put<Coach>(`${this.baseUrl}/coaches/${id}/update`, data, { headers });
  }

  getCoachProfile(id: string): Observable<Coach> {
    const headers = this.getHeaders();
    return this.http.get<Coach>(`${this.baseUrl}/coaches/${id}/details`, { headers });
  }

  getCoachSeances(id: string): Observable<any[]> {
    const headers = this.getHeaders();
    return this.http.get<any[]>(`${this.baseUrl}/coaches/${id}/seances`, { headers });
  }

  addSeance(id: string, seance: any): Observable<any> {
    const headers = this.getHeaders();
    return this.http.post<any>(`${this.baseUrl}/coaches/${id}/seances`, seance, { headers });
  }

  // ================= NEW METHODS FOR COACH =================
  
  /**
   * Get all athletes assigned to a specific coach
   */
  getAthletesByCoachId(coachId: string): Observable<Athlete[]> {
    const headers = this.getHeaders();
    return this.http.get<Athlete[]>(`${this.baseUrl}/coaches/${coachId}/athletes`, { headers });
  }

  /**
   * Get all seances for a coach
   */
  getAllSeances(coachId: string): Observable<Seance[]> {
    const headers = this.getHeaders();
    return this.http.get<Seance[]>(`${this.baseUrl}/coaches/${coachId}/seances`, { headers });
  }

  /**
   * Get a single session by ID
   */
  getSeanceById(seanceId: string): Observable<Seance> {
    const headers = this.getHeaders();
    return this.http.get<Seance>(`${this.baseUrl}/coaches/seances/${seanceId}`, { headers });
  }

  /**
   * Create a new session
   */
  createSeance(coachId: string, seance: any): Observable<Seance> {
    const headers = this.getHeaders();
    return this.http.post<Seance>(`${this.baseUrl}/coaches/${coachId}/seances`, seance, { headers });
  }

  /**
   * Update an existing session
   */
  updateSeance(coachId: string, seanceId: string, seance: any): Observable<Seance> {
    const headers = this.getHeaders();
    return this.http.put<Seance>(`${this.baseUrl}/coaches/${coachId}/seances/${seanceId}`, seance, { headers });
  }

  /**
   * Delete a session
   */
  deleteSeance(coachId: string, seanceId: string): Observable<void> {
    const headers = this.getHeaders();
    return this.http.delete<void>(`${this.baseUrl}/coaches/${coachId}/seances/${seanceId}`, { headers });
  }

  /**
   * Toggle session completion status
   */
  toggleSeanceComplete(seanceId: string): Observable<Seance> {
    const headers = this.getHeaders();
    return this.http.patch<Seance>(`${this.baseUrl}/coaches/seances/${seanceId}/toggle-complete`, {}, { headers });
  }

  /**
   * Get all available athletes
   */
  getAvailableAthletes(): Observable<Athlete[]> {
    const headers = this.getHeaders();
    return this.http.get<Athlete[]>(`${this.baseUrl}/coaches/athletes/all`, { headers });
  }

  /**
   * Get seances by athlete ID
   */
  getSeancesByAthleteId(athleteId: string): Observable<Seance[]> {
    const headers = this.getHeaders();
    return this.http.get<Seance[]>(`${this.baseUrl}/coaches/athletes/${athleteId}/seances`, { headers });
  }

  /**
   * Get seances for the currently logged in athlete
   */
  getAthleteMySeances(athleteId: string): Observable<Seance[]> {
  const headers = this.getHeaders();
  // Use the existing endpoint /athletes/{id}/seances instead of /my-seances
  return this.http.get<Seance[]>(`${this.baseUrl}/athletes/${athleteId}/seances`, { headers });
}

  // ================= STAFF MEDICAL (AUTHENTICATED) =================
  
  updateStaff(id: string, data: StaffMedical): Observable<StaffMedical> {
    const headers = this.getHeaders();
    return this.http.put<StaffMedical>(`${this.baseUrl}/staff/${id}/update`, data, { headers });
  }

  getStaffProfile(id: string): Observable<StaffMedical> {
    const headers = this.getHeaders();
    return this.http.get<StaffMedical>(`${this.baseUrl}/staff/${id}/details`, { headers });
  }

  addConseil(staffId: string, athleteId: string, conseil: any): Observable<any> {
    const headers = this.getHeaders();
    return this.http.post<any>(`${this.baseUrl}/staff/${staffId}/conseils/${athleteId}`, conseil, { headers });
  }

  getConseilsByAthlete(athleteId: string): Observable<any[]> {
    const headers = this.getHeaders();
    return this.http.get<any[]>(`${this.baseUrl}/staff/athletes/${athleteId}/conseils`, { headers });
  }

  // ================= ADMIN (AUTHENTICATED) =================
  
  updateAdmin(id: string, data: Admin): Observable<Admin> {
    const headers = this.getHeaders();
    return this.http.put<Admin>(`${this.baseUrl}/admin/users/${id}`, data, { headers });
  }

  getAdminProfile(id: string): Observable<Admin> {
    const headers = this.getHeaders();
    return this.http.get<Admin>(`${this.baseUrl}/users/${id}`, { headers });
  }

  // ================= ALL USERS (ADMIN SIDE - AUTHENTICATED) =================
  
  getAllAdmins(): Observable<Admin[]> {
    const headers = this.getHeaders();
    return this.http.get<Admin[]>(`${this.baseUrl}/admin/users?role=ADMIN`, { headers });
  }

  getAllAthletes(): Observable<Athlete[]> {
    const headers = this.getHeaders();
    return this.http.get<Athlete[]>(`${this.baseUrl}/users/role/ATHLETE`, { headers });
  }

  getAllCoaches(): Observable<Coach[]> {
    const headers = this.getHeaders();
    return this.http.get<Coach[]>(`${this.baseUrl}/users/role/COACH`, { headers });
  }

  getAllStaff(): Observable<StaffMedical[]> {
    const headers = this.getHeaders();
    return this.http.get<StaffMedical[]>(`${this.baseUrl}/users/role/STAFF`, { headers });
  }

  deleteUser(role: string, id: string): Observable<void> {
    const headers = this.getHeaders();
    return this.http.delete<void>(`${this.baseUrl}/users/${id}`, { headers });
  }

  // ================= VERIFICATION =================
  
  sendVerificationCode(email: string): Observable<void> {
    const params = new HttpParams().set('email', email);
    return this.http.post<void>(`${this.baseUrl}/users/send-verification`, null, { params });
  }

  verifyCode(email: string, code: string): Observable<User> {
    const params = new HttpParams()
      .set('email', email)
      .set('code', code);
    return this.http.post<User>(`${this.baseUrl}/users/verify`, null, { params });
  }

  forgotPassword(email: string): Observable<any> {
    return this.http.post(`${this.baseUrl}/users/forgot-password?email=${email}`, {});
  }

  resetPassword(token: string, newPassword: string): Observable<any> {
    return this.http.post(`${this.baseUrl}/users/reset-password?token=${token}&newPassword=${newPassword}`, {});
  }

  // ================= COACH ASSIGNMENT METHODS =================
  
  getAvailableCoachesForAthlete(athleteId: string): Observable<Coach[]> {
    const headers = this.getHeaders();
    return this.http.get<Coach[]>(`${this.baseUrl}/athletes/${athleteId}/available-coaches`, { headers });
  }

  assignCoachToAthlete(athleteId: string, coachId: string): Observable<Athlete> {
    const headers = this.getHeaders();
    return this.http.post<Athlete>(`${this.baseUrl}/athletes/${athleteId}/assign-coach/${coachId}`, {}, { headers });
  }

  removeCoachFromAthlete(athleteId: string): Observable<Athlete> {
    const headers = this.getHeaders();
    return this.http.delete<Athlete>(`${this.baseUrl}/athletes/${athleteId}/remove-coach`, { headers });
  }

  getAssignedCoachForAthlete(athleteId: string): Observable<Coach> {
    const headers = this.getHeaders();
    return this.http.get<Coach>(`${this.baseUrl}/athletes/${athleteId}/assigned-coach`, { headers });
  }

  // ================= HELPER METHODS =================
  
  private getHeaders(): HttpHeaders {
    const token = this.getToken();
    return new HttpHeaders({
      'Authorization': `Bearer ${token}`
    });
  }

  hasRole(role: string): boolean {
    const user = this.currentUserValue;
    return user && user.role === role;
  }

  getCurrentUserRole(): string | null {
    const user = this.currentUserValue;
    return user ? user.role : null;
  }

// In user.service.ts - REPLACE the incorrect methods with these:

getCurrentUserIdSync(): string {
  // Try to get from localStorage directly
  const userStr = localStorage.getItem('user');  // Note: it's 'user', not 'currentUser'
  if (userStr) {
    try {
      const user = JSON.parse(userStr);
      return user.id || '';
    } catch (e) {
      return '';
    }
  }
  return '';
}

// Simple synchronous method - use this in your component
getCurrentUserId(): string {
  // Try to get from currentUserValue first
  const user = this.currentUserValue;
  if (user && user.id) {
    return user.id;
  }
  
  // Fallback to localStorage
  const userStr = localStorage.getItem('user');
  if (userStr) {
    try {
      const user = JSON.parse(userStr);
      return user.id || '';
    } catch (e) {
      return '';
    }
  }
  return '';
}

// Keep this if you need async version
async getCurrentUserIdAsync(): Promise<string> {
  return new Promise((resolve) => {
    // Try to get from currentUser observable
    this.currentUser.subscribe(user => {
      if (user && user.id) {
        resolve(user.id);
      } else {
        // Fallback to sync
        resolve(this.getCurrentUserId());
      }
    });
  });
}

  getProfileImage(userId: string, role: string): Observable<Blob> {
    const headers = this.getHeaders();
    return this.http.get(`${this.baseUrl}/users/${userId}/image`, {
      headers,
      responseType: 'blob'
    });
  }

  // ================= NOTIFICATION EMAILS =================

  /**
   * Envoyer notification d'activation de compte
   */
  sendAccountActivatedEmail(email: string): Observable<any> {
    const params = new HttpParams().set('email', email);
    const headers = this.getHeaders();
    return this.http.post(`${this.baseUrl}/notifications/account-activated`, null, { 
      params, 
      headers 
    });
  }

  /**
   * Envoyer notification de désactivation de compte
   */
  sendAccountDeactivatedEmail(email: string): Observable<any> {
    const params = new HttpParams().set('email', email);
    const headers = this.getHeaders();
    return this.http.post(`${this.baseUrl}/notifications/account-deactivated`, null, { 
      params, 
      headers 
    });
  }

  /**
   * Envoyer notification de suppression de compte
   */
  sendAccountDeletedEmail(email: string): Observable<any> {
    const params = new HttpParams().set('email', email);
    const headers = this.getHeaders();
    return this.http.post(`${this.baseUrl}/notifications/account-deleted`, null, { 
      params, 
      headers 
    });
  }

  getPublicStats(): Observable<any> {
    return this.http.get<any>(`${this.baseUrl}/public/stats`);
  }

  /**
   * Update user with role-specific details in one request
   */
  updateUserWithRoleDetails(userId: string, data: any): Observable<any> {
    const headers = this.getHeaders();
    return this.http.put(`${this.baseUrl}/users/${userId}/update-with-role`, data, { headers });
  }

  // user.service.ts - Ajouter cette méthode

  /**
   * Get user from users collection (has email, nomComplet, etc.)
   */
  getUserFromUsersCollection(userId: string): Observable<User> {
    const headers = this.getHeaders();  // <-- IMPORTANT: Utiliser getHeaders()
    console.log('Fetching user from users collection:', userId);
    return this.http.get<User>(`${this.baseUrl}/users/${userId}`, { headers });
  }
}