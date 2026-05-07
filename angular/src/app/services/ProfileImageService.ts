// profile-image.service.ts
import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable } from 'rxjs';
import { AuthService } from './auth.service'; // ← Changé de UserService à AuthService

export interface ProfileImageResponse {
  message: string;
  imageUrl: string;
  format: string;
  user: any;
}

@Injectable({
  providedIn: 'root'
})
export class ProfileImageService {
  private baseUrl = 'http://localhost:8081/pfe';

  constructor(
    private http: HttpClient,
    private authService: AuthService // ← Changé
  ) {}

  /**
   * Upload profile image
   */
  uploadProfileImage(userId: string, file: File): Observable<ProfileImageResponse> {
    const formData = new FormData();
    formData.append('file', file);
    
    // Pas de token nécessaire car public
    return this.http.post<ProfileImageResponse>(
      `${this.baseUrl}/profile-image/upload/${userId}`, 
      formData
    );
  }

  /**
   * Delete profile image
   */
  deleteProfileImage(userId: string): Observable<any> {
    const headers = this.getHeaders();
    return this.http.delete(`${this.baseUrl}/profile-image/delete/${userId}`, { headers });
  }

  /**
   * Get headers with authorization token
   */
  private getHeaders(): HttpHeaders {
    const token = this.authService.getToken();
    return new HttpHeaders({
      'Authorization': `Bearer ${token}`
    });
  }
}