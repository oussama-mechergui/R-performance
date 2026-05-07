// dashboard.service.ts
import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable, forkJoin, of, throwError } from 'rxjs';
import { map, catchError, switchMap } from 'rxjs/operators';
import { UserService } from './user.service';
import { Dashboard, MesureTemporelle, Performance, Conseil, AthleteDashboardData } from '../models/athlete-dashboard.model';

export { AthleteDashboardData };

@Injectable({
  providedIn: 'root'
})
export class DashboardService {
  private baseUrl = 'http://localhost:8081/pfe';

  constructor(
    private http: HttpClient,
    private userService: UserService
  ) {}

  // ===================== HEADER HELPER =====================

  private getHeaders(): HttpHeaders {
    const token = this.userService.getToken();
    if (!token) {
      console.warn('DashboardService: No token found, requests will fail with 401');
      return new HttpHeaders({ 'Content-Type': 'application/json' });
    }
    return new HttpHeaders({
      'Authorization': `Bearer ${token}`,
      'Content-Type': 'application/json'
    });
  }

  private isTokenAvailable(): boolean {
    const token = this.userService.getToken();
    return !!token && token !== 'null' && token.trim() !== '';
  }

  // ===================== DASHBOARD ENDPOINTS =====================

  getDashboardByAthleteId(athleteId: string): Observable<Dashboard> {
    if (!athleteId || athleteId === 'undefined') {
      console.error('getDashboardByAthleteId called with invalid athleteId:', athleteId);
      return throwError(() => new Error('Invalid athlete ID'));
    }

    if (!this.isTokenAvailable()) {
      console.error('DashboardService: No valid token for getDashboardByAthleteId');
      return throwError(() => new Error('No authentication token'));
    }

    const headers = this.getHeaders();
    console.log('Fetching dashboard for athlete ID:', athleteId);
    return this.http.get<Dashboard>(`${this.baseUrl}/dashboards/athlete/${athleteId}`, { headers })
      .pipe(
        catchError(error => {
          console.error('Error fetching dashboard:', error);
          throw error;
        })
      );
  }

  getDashboardByLicence(licence: string): Observable<Dashboard> {
    const headers = this.getHeaders();
    return this.http.get<Dashboard>(`${this.baseUrl}/dashboards/licence/${licence}`, { headers });
  }

  // ===================== MESURES =====================

  getMesuresByDashboardId(dashboardId: string): Observable<MesureTemporelle[]> {
    if (!dashboardId) {
      return of([]);
    }
    if (!this.isTokenAvailable()) {
      console.warn('DashboardService: No valid token for getMesuresByDashboardId');
      return of([]);
    }
    const headers = this.getHeaders();
    return this.http.get<MesureTemporelle[]>(`${this.baseUrl}/mesures/dashboard/${dashboardId}`, { headers })
      .pipe(catchError(() => of([])));
  }

  // ===================== PERFORMANCES =====================

  getPerformancesByDashboardId(dashboardId: string): Observable<Performance[]> {
    if (!dashboardId) {
      return of([]);
    }
    if (!this.isTokenAvailable()) {
      console.warn('DashboardService: No valid token for getPerformancesByDashboardId');
      return of([]);
    }
    const headers = this.getHeaders();
    return this.http.get<Performance[]>(`${this.baseUrl}/performances/dashboard/${dashboardId}`, { headers })
      .pipe(catchError(() => of([])));
  }

  // ===================== CONSEILS =====================

  getConseilsByAthleteId(athleteId: string): Observable<Conseil[]> {
    if (!athleteId || athleteId === 'undefined') {
      return of([]);
    }
    if (!this.isTokenAvailable()) {
      console.warn('DashboardService: No valid token for getConseilsByAthleteId');
      return of([]);
    }
    const headers = this.getHeaders();
    return this.http.get<Conseil[]>(`${this.baseUrl}/conseils/athlete/${athleteId}`, { headers })
      .pipe(catchError(() => of([])));
  }

  // ===================== ATHLETE DETAILS =====================

  getAthleteDetails(athleteId: string): Observable<any> {
    if (!athleteId || athleteId === 'undefined') {
      console.error('getAthleteDetails called with invalid athleteId:', athleteId);
      return of(null);
    }
    if (!this.isTokenAvailable()) {
      console.warn('DashboardService: No valid token for getAthleteDetails');
      return of(null);
    }
    const headers = this.getHeaders();
    console.log('Fetching athlete details for ID:', athleteId);
    return this.http.get(`${this.baseUrl}/athletes/${athleteId}/details`, { headers })
      .pipe(
        catchError(error => {
          console.error('Error fetching athlete details:', error);
          return of(null);
        })
      );
  }

  getAthleteRoleDetails(athleteId: string): Observable<any> {
    if (!athleteId || athleteId === 'undefined') {
      return of(null);
    }
    if (!this.isTokenAvailable()) {
      return of(null);
    }
    const headers = this.getHeaders();
    return this.http.get(`${this.baseUrl}/athletes/${athleteId}/details`, { headers })
      .pipe(
        catchError(error => {
          console.error('Error fetching athlete role details:', error);
          return of(null);
        })
      );
  }

  // ===================== COMPLETE DASHBOARD =====================

  getAthleteCompleteDashboard(athleteId: string, athleteData?: any): Observable<AthleteDashboardData> {
    console.log('Getting complete dashboard for athlete ID:', athleteId);

    if (!athleteId || athleteId === 'undefined') {
      console.error('Invalid athlete ID for complete dashboard');
      return of(this.buildEmptyResult(null, athleteId, athleteData));
    }

    if (!this.isTokenAvailable()) {
      console.error('DashboardService: No valid token for getAthleteCompleteDashboard');
      return of(this.buildEmptyResult(null, athleteId, athleteData));
    }

    const athleteDetails$ = athleteData ? of(athleteData) : this.getAthleteDetails(athleteId);

    return athleteDetails$.pipe(
      switchMap(athlete => {
        const resolvedAthlete = athlete || athleteData || null;

        if (!resolvedAthlete) {
          console.warn('Athlete details not available, loading dashboard without athlete info');
        }

        return this.getDashboardByAthleteId(athleteId).pipe(
          switchMap(dashboard => {
            const dashboardId = dashboard?.idDashboard;
            console.log('Dashboard found, ID:', dashboardId);

            if (!dashboardId) {
              console.log('No dashboard ID found, returning dashboard with empty data');
              return of({ dashboard, mesures: [] as MesureTemporelle[], performances: [] as Performance[], conseils: [] as Conseil[] });
            }

            return forkJoin({
              dashboard: of(dashboard),
              mesures: this.getMesuresByDashboardId(dashboardId),
              performances: this.getPerformancesByDashboardId(dashboardId),
              conseils: this.getConseilsByAthleteId(athleteId)
            });
          }),
          catchError(error => {
            console.warn('Dashboard not found or error, building empty structure:', error.status || error.message);
            return of({
              dashboard: this.createEmptyDashboard(athleteId, resolvedAthlete || {}),
              mesures: [] as MesureTemporelle[],
              performances: [] as Performance[],
              conseils: [] as Conseil[]
            });
          }),
          map(({ dashboard, mesures, performances, conseils }) => {
            const sortedMesures = [...(mesures || [])].sort(
              (a, b) => new Date(b.dateMesure).getTime() - new Date(a.dateMesure).getTime()
            );
            const sortedPerformances = [...(performances || [])].sort(
              (a, b) => new Date(b.date).getTime() - new Date(a.date).getTime()
            );
            const sortedConseils = [...(conseils || [])].sort(
              (a, b) => {
                const dateA = a.dateConseil ? new Date(a.dateConseil).getTime() : 0;
                const dateB = b.dateConseil ? new Date(b.dateConseil).getTime() : 0;
                return dateB - dateA;
              }
            );

            console.log(`Loaded — Mesures: ${sortedMesures.length}, Performances: ${sortedPerformances.length}, Conseils: ${sortedConseils.length}`);

            return {
              athlete: resolvedAthlete,
              dashboard,
              mesures: sortedMesures,
              performances: sortedPerformances,
              conseils: sortedConseils,
              derniereMesure: sortedMesures[0],
              dernierePerformance: sortedPerformances[0]
            };
          })
        );
      })
    );
  }

  // ===================== PRIVATE HELPERS =====================

  private buildEmptyResult(dashboard: Dashboard | null, athleteId: string, athleteData?: any): AthleteDashboardData {
    return {
      athlete: athleteData || null,
      dashboard: dashboard || this.createEmptyDashboard(athleteId, athleteData || {}),
      mesures: [],
      performances: [],
      conseils: [],
      derniereMesure: undefined,
      dernierePerformance: undefined
    };
  }

  private createEmptyDashboard(athleteId: string, athleteData: any): Dashboard {
    return {
      idDashboard: '',
      licence: athleteData?.codeAthlete?.toString() || '',
      nomAthlete: athleteData?.nomComplet || '',
      dateNaissance: athleteData?.dateNaissance,
      age: athleteData?.age || 0,
      catégorie: '',
      poste: athleteData?.specialiteAthlete || '',
      saison: `${new Date().getFullYear()}/${new Date().getFullYear() + 1}`,
      athlete: { id: athleteId }
    };
  }

  // ===================== EVOLUTION HELPERS =====================

  getLatestMeasure(dashboardId: string): Observable<MesureTemporelle> {
    if (!dashboardId) {
      return throwError(() => new Error('Invalid dashboard ID'));
    }
    const headers = this.getHeaders();
    return this.http.get<MesureTemporelle>(`${this.baseUrl}/mesures/dashboard/${dashboardId}/derniere`, { headers })
      .pipe(
        catchError(error => {
          console.error('Error fetching latest measure:', error);
          throw error;
        })
      );
  }

  getPerformanceEvolution(dashboardId: string, metric: string = 'vma'): Observable<any[]> {
    return this.getPerformancesByDashboardId(dashboardId).pipe(
      map(performances =>
        (performances || [])
          .filter(p => p.indicateursSpecifiques?.[metric as keyof typeof p.indicateursSpecifiques] !== undefined)
          .map(p => ({
            date: p.date,
            value: p.indicateursSpecifiques![metric as keyof typeof p.indicateursSpecifiques],
            vitesse: p.vitesse,
            endurance: p.endurance,
            force: p.force
          }))
          .sort((a, b) => new Date(a.date).getTime() - new Date(b.date).getTime())
      )
    );
  }

  getMeasureEvolution(dashboardId: string): Observable<any[]> {
    return this.getMesuresByDashboardId(dashboardId).pipe(
      map(mesures =>
        (mesures || [])
          .map(m => ({
            date: m.dateMesure,
            poids: m.poids,
            taille: m.taille,
            imc: m.imc,
            pourcentageMG: m.pourcentageMG
          }))
          .sort((a, b) => new Date(a.date).getTime() - new Date(b.date).getTime())
      )
    );
  }

  
  
}