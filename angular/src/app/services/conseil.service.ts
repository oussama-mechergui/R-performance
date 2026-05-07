import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable } from 'rxjs';
import { UserService } from './user.service';
import { Conseil } from '../models/athlete-dashboard.model';

@Injectable({
  providedIn: 'root'
})
export class ConseilService {
  private baseUrl = 'http://localhost:8081/pfe';

  constructor(
    private http: HttpClient,
    private userService: UserService
  ) {}

  addConseil(conseil: Conseil): Observable<Conseil> {
    const headers = this.getHeaders();
    return this.http.post<Conseil>(`${this.baseUrl}/conseils/addConseil`, conseil, { headers });
  }

  updateConseil(id: string, conseil: Conseil): Observable<Conseil> {
    const headers = this.getHeaders();
    return this.http.put<Conseil>(`${this.baseUrl}/conseils/updateConseil/${id}`, conseil, { headers });
  }

  deleteConseil(id: string): Observable<void> {
    const headers = this.getHeaders();
    return this.http.delete<void>(`${this.baseUrl}/conseils/deleteConseil/${id}`, { headers });
  }

  getConseilById(id: string): Observable<Conseil> {
    const headers = this.getHeaders();
    return this.http.get<Conseil>(`${this.baseUrl}/conseils/getConseilById/${id}`, { headers });
  }

  getAllConseils(): Observable<Conseil[]> {
    const headers = this.getHeaders();
    return this.http.get<Conseil[]>(`${this.baseUrl}/conseils/getAllConseils`, { headers });
  }

  getConseilsByAthleteId(athleteId: string): Observable<Conseil[]> {
    const headers = this.getHeaders();
    return this.http.get<Conseil[]>(`${this.baseUrl}/conseils/athlete/${athleteId}`, { headers });
  }

  getConseilsByStaffId(staffId: string): Observable<Conseil[]> {
    const headers = this.getHeaders();
    return this.http.get<Conseil[]>(`${this.baseUrl}/conseils/staff/${staffId}`, { headers });
  }

  private getHeaders(): HttpHeaders {
    const token = this.userService.getToken();
    return new HttpHeaders({
      'Authorization': `Bearer ${token}`
    });
  }
}