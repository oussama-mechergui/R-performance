// email.service.ts
import { Injectable } from '@angular/core';
import { HttpClient, HttpParams, HttpHeaders } from '@angular/common/http';
import { Observable, throwError } from 'rxjs';
import { catchError } from 'rxjs/operators';

@Injectable({
  providedIn: 'root'
})
export class EmailService {
  private baseUrl = 'http://localhost:8081/pfe';

  constructor(private http: HttpClient) {}

  private getHeaders(): HttpHeaders {
    const token = localStorage.getItem('token');
    if (!token) {
      console.warn('No token found');
      return new HttpHeaders();
    }
    return new HttpHeaders({
      'Authorization': `Bearer ${token}`,
      'Content-Type': 'application/json'
    });
  }

  sendSeancesPlan(
    athleteId: string, 
    coachName: string, 
    startDate?: Date | null, 
    endDate?: Date | null
  ): Observable<any> {
    console.log('=== Sending seances plan ===');
    console.log('Athlete ID:', athleteId);
    console.log('Coach Name:', coachName);
    console.log('Start Date:', startDate);
    console.log('End Date:', endDate);
    
    let params = new HttpParams()
      .set('coachName', coachName);
    
    if (startDate) {
      const formattedStart = new Date(startDate).toISOString().split('T')[0];
      params = params.set('startDate', formattedStart);
      console.log('Formatted start date:', formattedStart);
    }
    if (endDate) {
      const formattedEnd = new Date(endDate).toISOString().split('T')[0];
      params = params.set('endDate', formattedEnd);
      console.log('Formatted end date:', formattedEnd);
    }

    const url = `${this.baseUrl}/email/send-seances-plan/${athleteId}`;
    console.log('URL:', url);
    console.log('Params:', params.toString());

    return this.http.post(url, null, { 
      params, 
      headers: this.getHeaders() 
    }).pipe(
      catchError((error) => {
        console.error('Error in sendSeancesPlan:', error);
        console.error('Error details:', error.error);
        return throwError(() => error);
      })
    );
  }
}