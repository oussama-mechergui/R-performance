import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable } from 'rxjs';
import { UserService } from './user.service';
import { AnalyseResponse } from '../models/athlete-dashboard.model';

// Ré-exporter pour faciliter l'import
export { AnalyseResponse };

@Injectable({
  providedIn: 'root'
})
export class AiService {
  private baseUrl = 'http://localhost:8081/pfe';

  constructor(
    private http: HttpClient,
    private userService: UserService
  ) {}

  uploadFile(file: File, saison: string, coachId: string): Observable<AnalyseResponse> {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('saison', saison);
    formData.append('coachId', coachId);
    
    const httpOptions = {
      headers: new HttpHeaders({
        'Authorization': `Bearer ${this.userService.getToken()}`
      })
    };
    
    return this.http.post<AnalyseResponse>(`${this.baseUrl}/ai/analyze`, formData, httpOptions);
  }
}