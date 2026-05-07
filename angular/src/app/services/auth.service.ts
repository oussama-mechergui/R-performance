// auth.service.ts
import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import { Router } from '@angular/router';
import { User } from '../models/user.model'; 

export interface RegisterRequest {
  nomComplet: string;
  email: string;
  motDePass: string;
}

export interface RegisterResponse {
  message: string;
  userId: string;
  email: string;
}

export interface LoginRequest {
  email: string;
  password: string;
}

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

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private baseUrl = 'http://localhost:8081/pfe';
  private currentUserSubject: any = null;

  constructor(
    private http: HttpClient,
    private router: Router
  ) {
    const savedUser = localStorage.getItem('user');
    if (savedUser) {
      try {
        this.currentUserSubject = JSON.parse(savedUser);
      } catch (e) {
        console.error('Error parsing saved user:', e);
      }
    }
  }

  // ===================== REGISTRATION METHODS =====================

  register(userData: RegisterRequest): Observable<RegisterResponse> {
    return this.http.post<RegisterResponse>(`${this.baseUrl}/users/register`, userData);
  }

  uploadDocument(userId: string, file: File): Observable<any> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post(`${this.baseUrl}/documents/upload/${userId}`, formData);
  }

  uploadProfileImage(userId: string, file: File): Observable<any> {
    const formData = new FormData();
    formData.append('file', file);
    // Utiliser l'endpoint public pour l'inscription
    return this.http.post(`${this.baseUrl}/profile-image/upload/${userId}`, formData);
  }

  uploadProfileImageAuth(userId: string, file: File): Observable<any> {
    const formData = new FormData();
    formData.append('file', file);
    // Utiliser l'endpoint avec authentification
    return this.http.post(`${this.baseUrl}/profile-image/upload-auth/${userId}`, formData, {
      headers: { 'Authorization': `Bearer ${this.getToken()}` }
    });
  }

  sendVerificationCode(email: string): Observable<any> {
    return this.http.post(`${this.baseUrl}/users/send-verification?email=${email}`, {});
  }

  verifyCode(email: string, code: string): Observable<any> {
    return this.http.post(`${this.baseUrl}/users/verify?email=${email}&code=${code}`, {});
  }

  // ===================== LOGIN METHODS =====================

  login(email: string, password: string): Observable<AuthResponse> {
    const loginData: LoginRequest = { email, password };
    
    return this.http.post<AuthResponse>(`${this.baseUrl}/auth/login`, loginData).pipe(
      tap(response => {
        if (response && response.token) {
          this.setSession(response);
        }
      })
    );
  }

  private setSession(authResponse: AuthResponse): void {
    localStorage.setItem('token', authResponse.token);
    localStorage.setItem('user', JSON.stringify(authResponse));
    this.currentUserSubject = authResponse;
  }

  logout(): void {
    localStorage.removeItem('token');
    localStorage.removeItem('user');
    localStorage.removeItem('pendingUser');
    localStorage.removeItem('verificationEmail');
    localStorage.removeItem('verificationMode');
    localStorage.removeItem('pendingRegistration');
    this.currentUserSubject = null;
    this.router.navigate(['/login']);
  }

  getCurrentUser(): AuthResponse | null {
    return this.currentUserSubject;
  }

  getToken(): string | null {
    return localStorage.getItem('token');
  }

  isLoggedIn(): boolean {
    return !!this.getToken();
  }

  getCurrentUserRole(): string | null {
    return this.currentUserSubject?.role || null;
  }

  getCurrentUserId(): string | null {
    return this.currentUserSubject?.id || null;
  }

  hasRole(role: string): boolean {
    return this.currentUserSubject?.role === role;
  }

  // ===================== PASSWORD MANAGEMENT =====================

  forgotPassword(email: string): Observable<any> {
    return this.http.post(`${this.baseUrl}/users/forgot-password?email=${email}`, {});
  }

  resetPassword(token: string, newPassword: string): Observable<any> {
    return this.http.post(`${this.baseUrl}/users/reset-password?token=${token}&newPassword=${newPassword}`, {});
  }

  // ===================== UPDATE USER =====================

  updateUser(userId: string, userData: Partial<User>): Observable<User> {
    return this.http.put<User>(`${this.baseUrl}/users/${userId}`, userData).pipe(
      tap(response => {
        const currentUser = this.getCurrentUser();
        if (currentUser && currentUser.id === userId) {
          const updatedUser = { ...currentUser, ...response };
          localStorage.setItem('user', JSON.stringify(updatedUser));
          this.currentUserSubject = updatedUser;
        }
      })
    );
  }

  // ===================== NOTIFICATION EMAILS =====================

  sendAccountActivatedEmail(email: string): Observable<any> {
    return this.http.post(`${this.baseUrl}/notifications/account-activated?email=${email}`, {});
  }

  sendAccountDeactivatedEmail(email: string): Observable<any> {
    return this.http.post(`${this.baseUrl}/notifications/account-deactivated?email=${email}`, {});
  }

  sendAccountDeletedEmail(email: string): Observable<any> {
    return this.http.post(`${this.baseUrl}/notifications/account-deleted?email=${email}`, {});
  }

  // ===================== HELPER METHODS =====================

  redirectBasedOnRole(user: AuthResponse): void {
    switch (user?.role) {
      case 'ATHLETE':
        this.router.navigate(['/athlete/athlete-profile']);
        break;
      case 'COACH':
        this.router.navigate(['/coach/coach-profile']);
        break;
      case 'STAFF':
      case 'STAFFMEDICAL':
        this.router.navigate(['/staff/staff-profile']);
        break;
      case 'ADMIN':
        this.router.navigate(['/admin/admin-profile']);
        break;
      default:
        this.router.navigate(['/dashboard']);
    }
  }

  handlePendingVerification(user: any, password: string): void {
    const pendingUser = {
      ...user,
      motDePass: password
    };
    localStorage.setItem('pendingUser', JSON.stringify(pendingUser));
    
    this.sendVerificationCode(user.email).subscribe({
      next: () => this.router.navigate(['/verify-account']),
      error: (err) => console.error('Error sending verification code:', err)
    });
  }

  // auth.service.ts - Ajouter cette méthode

  /**
   * Rafraîchir le token après changement d'email
   * Note: L'utilisateur doit se reconnecter car le token est basé sur l'email
   */
  refreshTokenAfterEmailChange(newEmail: string, password: string): Observable<AuthResponse> {
    // L'utilisateur doit se reconnecter avec le nouvel email
    return this.login(newEmail, password);
  }

  /**
   * Mettre à jour l'utilisateur dans localStorage sans changer le token
   * (Utilisé uniquement pour des changements qui n'affectent pas l'authentification)
   */
  updateLocalUser(updates: Partial<AuthResponse>): void {
    const currentUser = this.getCurrentUser();
    if (currentUser) {
      const updatedUser = { ...currentUser, ...updates };
      localStorage.setItem('user', JSON.stringify(updatedUser));
      this.currentUserSubject = updatedUser;
    }
  }

  refreshToken(email: string, password: string): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.baseUrl}/auth/refresh-token?email=${email}&password=${password}`, {});
  }

  /**
   * Fix user password when login fails
   * This will re-encode the password with BCrypt
   */
  fixUserPassword(email: string, password: string): Observable<any> {
      return this.http.post(`${this.baseUrl}/auth/fix-user-password`, null, {
          params: {
              email: email,
              newPassword: password
          }
      });
  }
}