// document.service.ts
import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable } from 'rxjs';
import { AuthService } from './auth.service';

@Injectable({
  providedIn: 'root'
})
export class DocumentService {
  private baseUrl = 'http://localhost:8081/pfe';

  constructor(
    private http: HttpClient,
    private authService: AuthService
  ) {}

  /**
   * Upload a document for a user
   */
  uploadDocument(userId: string, file: File): Observable<any> {
    const formData = new FormData();
    formData.append('file', file);
    
    const headers = this.getHeaders().delete('Content-Type');
    return this.http.post(`${this.baseUrl}/documents/upload/${userId}`, formData, { 
      headers: headers
    });
  }

  /**
   * Get document information for a user (Admin only)
   */
  getDocumentInfo(userId: string): Observable<any> {
    const headers = this.getHeaders();
    return this.http.get(`${this.baseUrl}/documents/info/${userId}`, { headers });
  }

  /**
   * Delete a user's document (Admin only)
   */
  deleteDocument(userId: string): Observable<any> {
    const headers = this.getHeaders();
    return this.http.delete(`${this.baseUrl}/documents/delete/${userId}`, { headers });
  }

  /**
   * Verify or unverify a user's document (Admin only)
   */
  verifyDocument(userId: string, verified: boolean): Observable<any> {
    const headers = this.getHeaders();
    return this.http.post(`${this.baseUrl}/documents/verify/${userId}?verified=${verified}`, {}, { headers });
  }

  /**
   * Download document - open in new tab with token in URL
   */
  downloadDocument(userId: string): void {
    const token = this.authService.getToken();
    const downloadUrl = `${this.baseUrl}/documents/download/${userId}?token=${token}`;
    
    // Open in new tab - the backend will redirect to Cloudinary
    window.open(downloadUrl, '_blank');
  }

  /**
   * View document in browser - open in new tab with token in URL
   */
  viewDocument(userId: string): void {
    const token = this.authService.getToken();
    const viewUrl = `${this.baseUrl}/documents/view/${userId}?token=${token}`;
    
    // Open in new tab - the backend will redirect to Cloudinary
    window.open(viewUrl, '_blank');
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