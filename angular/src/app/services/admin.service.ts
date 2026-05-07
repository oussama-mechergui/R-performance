// admin.service.ts - Complete file with DTO

import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable, throwError } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { AuthService } from './auth.service';
import { Athlete } from '../models/athlete.model';
import { Coach } from '../models/coach.model';
import { StaffMedical } from '../models/staff-medical.model';
import { Admin } from '../models/admin.model';
import { User } from '../models/user.model';

export interface AssignRoleRequest {
  role: string;
  specialiteAthlete?: string;
  specialiteCoach?: string;
  specialiteStaff?: string;
}

export interface UserWithRoleDetailsDTO {
  id: string;
  nomComplet: string;
  email: string;
  motDePass: string;
  verifie: boolean;
  active: boolean;
  role: string;
  imageUrl?: string;
  imagePublicId?: string;
  documentUrl?: string;
  documentPublicId?: string;
  documentVerified: boolean;
  documentName?: string;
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
export class AdminService {
  private baseUrl = 'http://localhost:8081/pfe';

  constructor(
    private http: HttpClient,
    private authService: AuthService
  ) {}

  private getHeaders(): HttpHeaders {
    const token = this.authService.getToken();
    if (!token) {
      console.warn('No token found in getHeaders()');
      return new HttpHeaders();
    }
    return new HttpHeaders({
      'Authorization': `Bearer ${token}`,
      'Content-Type': 'application/json'
    });
  }

  private handleError(error: any): Observable<never> {
    console.error('API Error:', error);
    let errorMessage = 'Une erreur est survenue';
    
    if (error.error instanceof ErrorEvent) {
      // Client-side error
      errorMessage = error.error.message;
    } else if (error.status === 401) {
      errorMessage = 'Session expirée. Veuillez vous reconnecter.';
      this.authService.logout();
    } else if (error.status === 403) {
      errorMessage = 'Vous n\'avez pas les droits nécessaires.';
    } else if (error.error?.message) {
      errorMessage = error.error.message;
    }
    
    return throwError(() => ({ ...error, message: errorMessage }));
  }

  // ===================== GESTION DES UTILISATEURS =====================

  /**
   * Get all pending users (role = PENDING)
   */
  getPendingUsers(): Observable<User[]> {
    return this.http.get<User[]>(`${this.baseUrl}/admin/pending-users`, { headers: this.getHeaders() })
      .pipe(catchError(this.handleError.bind(this)));
  }

  /**
   * Get all users (admin only)
   */
  getAllUsers(): Observable<User[]> {
    return this.http.get<User[]>(`${this.baseUrl}/admin/users`, { headers: this.getHeaders() })
      .pipe(catchError(this.handleError.bind(this)));
  }

  /**
   * Get all users with their role-specific details merged as DTOs
   * This returns users with all their specific fields (specialiteAthlete, codeAthlete, etc.)
   */
  getAllUsersWithDetails(): Observable<UserWithRoleDetailsDTO[]> {
    return this.http.get<UserWithRoleDetailsDTO[]>(`${this.baseUrl}/users/all-with-details`, { headers: this.getHeaders() })
      .pipe(catchError(this.handleError.bind(this)));
  }

  /**
   * Get users by role
   */
  getUsersByRole(role: string): Observable<User[]> {
    return this.http.get<User[]>(`${this.baseUrl}/users/role/${role}`, { headers: this.getHeaders() })
      .pipe(catchError(this.handleError.bind(this)));
  }

  /**
   * Get admin details
   */
  getAdminDetails(userId: string): Observable<Admin> {
    return this.http.get<Admin>(`${this.baseUrl}/users/${userId}`, { headers: this.getHeaders() })
      .pipe(catchError(this.handleError.bind(this)));
  }

  /**
   * Assign role to pending user
   */
  assignRole(userId: string, request: AssignRoleRequest): Observable<any> {
    const token = this.authService.getToken();
    if (!token) {
      console.error('No token found, user might be logged out');
      return throwError(() => new Error('No authentication token'));
    }
    return this.http.post(`${this.baseUrl}/admin/assign-role/${userId}`, request, { headers: this.getHeaders() })
      .pipe(catchError(this.handleError.bind(this)));
  }

  /**
   * Activate user account
   */
  activateUser(userId: string): Observable<any> {
    return this.http.put(`${this.baseUrl}/admin/activate/${userId}`, {}, { headers: this.getHeaders() })
      .pipe(catchError(this.handleError.bind(this)));
  }

  /**
   * Deactivate user account
   */
  deactivateUser(userId: string): Observable<any> {
    return this.http.put(`${this.baseUrl}/admin/deactivate/${userId}`, {}, { headers: this.getHeaders() })
      .pipe(catchError(this.handleError.bind(this)));
  }

  /**
   * Delete user (admin only)
   */
  deleteUser(userId: string): Observable<any> {
    return this.http.delete(`${this.baseUrl}/users/${userId}`, { headers: this.getHeaders() })
      .pipe(catchError(this.handleError.bind(this)));
  }

  // ===================== DONNÉES SPÉCIFIQUES PAR RÔLE =====================

  /**
   * Update athlete details
   */
  updateAthleteDetails(userId: string, data: Partial<Athlete>): Observable<Athlete> {
    return this.http.put<Athlete>(`${this.baseUrl}/athletes/${userId}/update`, data, { headers: this.getHeaders() })
      .pipe(catchError(this.handleError.bind(this)));
  }

  /**
   * Update coach details
   */
  updateCoachDetails(userId: string, data: Partial<Coach>): Observable<Coach> {
    return this.http.put<Coach>(`${this.baseUrl}/coaches/${userId}/update`, data, { headers: this.getHeaders() })
      .pipe(catchError(this.handleError.bind(this)));
  }

  /**
   * Update staff details
   */
  updateStaffDetails(userId: string, data: Partial<StaffMedical>): Observable<StaffMedical> {
    return this.http.put<StaffMedical>(`${this.baseUrl}/staff/${userId}/update`, data, { headers: this.getHeaders() })
      .pipe(catchError(this.handleError.bind(this)));
  }

  /**
   * Update admin details
   */
  updateAdminDetails(userId: string, data: Partial<Admin>): Observable<Admin> {
    return this.http.put<Admin>(`${this.baseUrl}/admin/users/${userId}`, data, { headers: this.getHeaders() })
      .pipe(catchError(this.handleError.bind(this)));
  }

  // ===================== COACH ASSIGNMENT (pour athlètes) =====================

  /**
   * Get available coaches for an athlete (admin and coach access)
   */
  getCoachesBySpecialty(athleteId: string): Observable<Coach[]> {
    return this.http.get<Coach[]>(`${this.baseUrl}/athletes/${athleteId}/available-coaches`, { headers: this.getHeaders() })
      .pipe(catchError(this.handleError.bind(this)));
  }

  /**
   * Get available coaches for an athlete (staff medical access)
   */
  getAvailableCoachesForAthleteStaff(athleteId: string): Observable<Coach[]> {
    return this.http.get<Coach[]>(`${this.baseUrl}/staff/athletes/${athleteId}/available-coaches`, { headers: this.getHeaders() })
      .pipe(catchError(this.handleError.bind(this)));
  }

  /**
   * Assign coach to athlete (admin and coach access)
   */
  assignCoach(athleteId: string, coachId: string): Observable<Athlete> {
    return this.http.post<Athlete>(`${this.baseUrl}/athletes/${athleteId}/assign-coach/${coachId}`, {}, { headers: this.getHeaders() })
      .pipe(catchError(this.handleError.bind(this)));
  }

  /**
   * Assign coach to athlete (staff medical access)
   */
  assignCoachStaff(athleteId: string, coachId: string): Observable<Athlete> {
    return this.http.post<Athlete>(`${this.baseUrl}/staff/athletes/${athleteId}/assign-coach/${coachId}`, {}, { headers: this.getHeaders() })
      .pipe(catchError(this.handleError.bind(this)));
  }

  /**
   * Remove coach from athlete (admin and coach access)
   */
  removeCoach(athleteId: string): Observable<Athlete> {
    return this.http.delete<Athlete>(`${this.baseUrl}/athletes/${athleteId}/remove-coach`, { headers: this.getHeaders() })
      .pipe(catchError(this.handleError.bind(this)));
  }

  /**
   * Remove coach from athlete (staff medical access)
   */
  removeCoachStaff(athleteId: string): Observable<Athlete> {
    return this.http.delete<Athlete>(`${this.baseUrl}/staff/athletes/${athleteId}/remove-coach`, { headers: this.getHeaders() })
      .pipe(catchError(this.handleError.bind(this)));
  }

  /**
   * Get assigned coach for athlete
   */
  getAssignedCoach(athleteId: string): Observable<Coach> {
    return this.http.get<Coach>(`${this.baseUrl}/athletes/${athleteId}/assigned-coach`, { headers: this.getHeaders() })
      .pipe(catchError(this.handleError.bind(this)));
  }

  // ===================== STAFF ASSIGNMENT FOR COACHES =====================

  /**
   * Get available staff members for a coach based on specialty (coach access)
   */
  getAvailableStaffForCoach(coachId: string): Observable<StaffMedical[]> {
    return this.http.get<StaffMedical[]>(`${this.baseUrl}/coaches/${coachId}/available-staff`, { headers: this.getHeaders() })
      .pipe(catchError(this.handleError.bind(this)));
  }

  /**
   * Get available staff for coach (admin access)
   */
  getAvailableStaffForCoachAdmin(coachId: string): Observable<StaffMedical[]> {
    return this.http.get<StaffMedical[]>(`${this.baseUrl}/admin/coaches/${coachId}/available-staff`, { headers: this.getHeaders() })
      .pipe(catchError(this.handleError.bind(this)));
  }

  /**
   * Assign staff to coach (coach or admin access)
   */
  assignStaffToCoach(coachId: string, staffId: string): Observable<Coach> {
    return this.http.post<Coach>(`${this.baseUrl}/coaches/${coachId}/assign-staff/${staffId}`, {}, { headers: this.getHeaders() })
      .pipe(catchError(this.handleError.bind(this)));
  }

  /**
   * Remove staff from coach (coach or admin access)
   */
  removeStaffFromCoach(coachId: string): Observable<Coach> {
    return this.http.delete<Coach>(`${this.baseUrl}/coaches/${coachId}/remove-staff`, { headers: this.getHeaders() })
      .pipe(catchError(this.handleError.bind(this)));
  }

  /**
   * Get assigned staff for coach
   */
  getAssignedStaffForCoach(coachId: string): Observable<StaffMedical> {
    return this.http.get<StaffMedical>(`${this.baseUrl}/coaches/${coachId}/assigned-staff`, { headers: this.getHeaders() })
      .pipe(catchError(this.handleError.bind(this)));
  }

  // ===================== UPDATE USER =====================

  /**
   * Update user with role-specific details
   * This is the unified update method that updates both common and role-specific fields
   */
  updateUserWithRoleDetails(userId: string, data: any): Observable<any> {
    const token = this.authService.getToken();
    if (!token) {
      console.error('No token found, user might be logged out');
      return throwError(() => new Error('No authentication token'));
    }
    return this.http.put(`${this.baseUrl}/users/${userId}/update-with-role`, data, { headers: this.getHeaders() })
      .pipe(catchError(this.handleError.bind(this)));
  }

  // ===================== UTILITY METHODS =====================

  /**
   * Force cleanup of role-specific collections (admin only)
   */
  forceCleanupCollections(): Observable<any> {
    return this.http.post(`${this.baseUrl}/admin/force-cleanup-all`, {}, { headers: this.getHeaders() })
      .pipe(catchError(this.handleError.bind(this)));
  }

  /**
   * Check if current user has required role
   */
  hasRole(role: string): boolean {
    const userRole = this.authService.getCurrentUserRole();
    return userRole === role;
  }

  /**
   * Check if current user is admin
   */
  isAdmin(): boolean {
    return this.hasRole('ADMIN');
  }

  /**
   * Check if current user is staff
   */
  isStaff(): boolean {
    return this.hasRole('STAFF');
  }

  /**
   * Check if current user is coach
   */
  isCoach(): boolean {
    return this.hasRole('COACH');
  }

  /**
   * Check if current user can assign coaches
   */
  canAssignCoach(): boolean {
    return this.isAdmin() || this.isStaff() || this.isCoach();
  }

  /**
   * Check if current user can assign staff
   */
  canAssignStaff(): boolean {
    return this.isAdmin() || this.isStaff() || this.isCoach();
  }
}