import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { UserService } from './user.service';
import { Rapport } from '../models/rapport.model';

@Injectable({
  providedIn: 'root'
})
export class RapportService {
  private baseUrl = 'http://localhost:8081/pfe';

  constructor(
    private http: HttpClient,
    private userService: UserService
  ) {}

  genererRapport(athleteId: string, typeRapport: string, dateDebut: string, dateFin: string): Observable<Rapport> {
    const headers = this.getHeaders();
    let params = new HttpParams()
      .set('typeRapport', typeRapport)
      .set('dateDebut', dateDebut)
      .set('dateFin', dateFin);
    
    return this.http.post<Rapport>(
      `${this.baseUrl}/rapports/generer/${athleteId}`,
      null,
      { headers, params }
    );
  }

  genererRapportParPeriode(athleteId: string, typeRapport: string, periode: string): Observable<Rapport> {
    const headers = this.getHeaders();
    let params = new HttpParams()
      .set('typeRapport', typeRapport)
      .set('periode', periode);
    
    return this.http.post<Rapport>(
      `${this.baseUrl}/rapports/generer/${athleteId}/periode`,
      null,
      { headers, params }
    );
  }

  genererRapportParSaison(athleteId: string, typeRapport: string, saison: string): Observable<Rapport> {
    const headers = this.getHeaders();
    let params = new HttpParams()
      .set('typeRapport', typeRapport)
      .set('saison', saison);
    
    return this.http.post<Rapport>(
      `${this.baseUrl}/rapports/generer/${athleteId}/saison`,
      null,
      { headers, params }
    );
  }

  genererRapportComplet(athleteId: string, typeRapport: string): Observable<Rapport> {
    const headers = this.getHeaders();
    let params = new HttpParams().set('typeRapport', typeRapport);
    
    return this.http.post<Rapport>(
      `${this.baseUrl}/rapports/generer/${athleteId}/complet`,
      null,
      { headers, params }
    );
  }

  getRapportsByAthleteId(athleteId: string): Observable<Rapport[]> {
    const headers = this.getHeaders();
    return this.http.get<Rapport[]>(
      `${this.baseUrl}/rapports/athlete/${athleteId}`,
      { headers }
    );
  }

  getRapportById(id: string): Observable<Rapport> {
    const headers = this.getHeaders();
    return this.http.get<Rapport>(
      `${this.baseUrl}/rapports/${id}`,
      { headers }
    );
  }

  telechargerRapportPDF(id: string): Observable<Blob> {
    const headers = this.getHeaders();
    return this.http.get(
      `${this.baseUrl}/rapports/export/pdf/${id}`,
      { headers, responseType: 'blob' }
    );
  }

  telechargerRapportWord(id: string): Observable<Blob> {
    const headers = this.getHeaders();
    return this.http.get(
      `${this.baseUrl}/rapports/export/word/${id}`,
      { headers, responseType: 'blob' }
    );
  }

  deleteRapport(id: string): Observable<void> {
    const headers = this.getHeaders();
    return this.http.delete<void>(
      `${this.baseUrl}/rapports/delete/${id}`,
      { headers }
    );
  }

  private getHeaders(): HttpHeaders {
    const token = this.userService.getToken();
    return new HttpHeaders({
      'Authorization': `Bearer ${token}`
    });
  }
}