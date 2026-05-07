import { Component, OnInit } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { AuthService } from '../../services/auth.service';
import { Router } from '@angular/router';

interface Athlete {
  id: string;
  nomComplet: string;
  email: string;
  specialiteAthlete: string;
  codeAthlete: number;
  coachId?: string;
  coachName?: string;
  active: boolean;
  verifie: boolean;
  imageUrl?: string;
}

interface Coach {
  id: string;
  nomComplet: string;
  email: string;
  specialiteCoach: string;
  staffId?: string;
  athletes: Athlete[];
  active: boolean;
  verifie: boolean;
  imageUrl?: string;
}

interface StaffDetails {
  specialiteStaff: string;
  id: string;
  nomComplet: string;
  imageUrl?: string;
}

@Component({
  selector: 'app-staff-athletes-by-coach',
  templateUrl: './staff-athletes-by-coach.component.html',
  styleUrls: ['./staff-athletes-by-coach.component.css']
})
export class StaffAthletesByCoachComponent implements OnInit {
  
  coaches: Coach[] = [];
  loading = false;
  errorMessage = '';
  staffId: string = '';
  staffSpecialty: string = '';
  staffImageUrl: string = '';
  
  // For UI
  expandedCoachId: string | null = null;
  searchTerm: string = '';

  constructor(
    private http: HttpClient,
    private authService: AuthService,
    private router: Router
  ) {}

  ngOnInit(): void {
    this.staffId = this.authService.getCurrentUserId() || '';
    this.loadData();
  }

  /**
   * Retourne l'icône Font Awesome en fonction de la spécialité
   */
  getSpecialtyIcon(specialty: string): string {
    const specialtyLower = specialty?.toLowerCase() || '';
    
    if (specialtyLower === 'football') {
      return 'fas fa-futbol';
    } else if (specialtyLower === 'basketball') {
      return 'fas fa-basketball-ball';
    } else if (specialtyLower === 'natation') {
      return 'fas fa-swimmer';
    } else {
      return 'fas fa-tag';
    }
  }

  /**
   * Retourne la classe CSS pour l'icône de spécialité (couleur différente par sport)
   */
  getSpecialtyIconClass(specialty: string): string {
    const specialtyLower = specialty?.toLowerCase() || '';
    
    if (specialtyLower === 'football') {
      return 'football-icon';
    } else if (specialtyLower === 'basketball') {
      return 'basketball-icon';
    } else if (specialtyLower === 'natation') {
      return 'natation-icon';
    } else {
      return 'specialty-icon';
    }
  }

  loadData(): void {
    this.loading = true;
    this.errorMessage = '';
    
    // First, get staff details to know the specialty
    this.getStaffDetails().subscribe({
      next: (staff: StaffDetails) => {
        this.staffSpecialty = staff.specialiteStaff;
        this.staffImageUrl = staff.imageUrl || '';
        console.log('Staff specialty:', this.staffSpecialty);
        
        if (!this.staffSpecialty) {
          this.errorMessage = 'Aucune spécialité assignée à ce staff';
          this.loading = false;
          return;
        }
        
        // Then get coaches with same specialty
        this.getCoachesBySpecialty(this.staffSpecialty).subscribe({
          next: (coaches: Coach[]) => {
            console.log('Coaches found:', coaches.length);
            
            // Filter coaches assigned to this staff
            const assignedCoaches = coaches.filter(
              coach => coach.staffId === this.staffId
            );
            
            console.log('Coaches assigned to this staff:', assignedCoaches.length);
            
            // For each coach, get their athletes
            this.loadAthletesForCoaches(assignedCoaches);
          },
          error: (error: any) => {
            console.error('Error loading coaches:', error);
            this.errorMessage = 'Erreur lors du chargement des coaches: ' + (error.message || 'Vérifiez votre connexion');
            this.loading = false;
          }
        });
      },
      error: (error: any) => {
        console.error('Error loading staff details:', error);
        this.errorMessage = 'Erreur lors du chargement des informations staff';
        this.loading = false;
      }
    });
  }

  getStaffDetails() {
    const headers = this.getHeaders();
    return this.http.get<StaffDetails>(`http://localhost:8081/pfe/staff/${this.staffId}/details`, { headers });
  }

  getCoachesBySpecialty(specialty: string) {
    const headers = this.getHeaders();
    return this.http.get<Coach[]>(`http://localhost:8081/pfe/users/coaches/by-specialty/${specialty}`, { headers });
  }

  loadAthletesForCoaches(coaches: Coach[]): void {
    if (coaches.length === 0) {
      this.loading = false;
      this.coaches = [];
      return;
    }
    
    let completedRequests = 0;
    
    coaches.forEach((coach, index) => {
      this.getAthletesByCoachId(coach.id).subscribe({
        next: (athletes: Athlete[]) => {
          coaches[index].athletes = athletes;
          completedRequests++;
          
          if (completedRequests === coaches.length) {
            this.coaches = coaches;
            this.loading = false;
          }
        },
        error: (error: any) => {
          console.error(`Error loading athletes for coach ${coach.id}:`, error);
          coaches[index].athletes = [];
          completedRequests++;
          
          if (completedRequests === coaches.length) {
            this.coaches = coaches;
            this.loading = false;
          }
        }
      });
    });
  }

  getAthletesByCoachId(coachId: string) {
    const headers = this.getHeaders();
    return this.http.get<Athlete[]>(`http://localhost:8081/pfe/coaches/${coachId}/athletes`, { headers });
  }

  toggleCoach(coachId: string): void {
    if (this.expandedCoachId === coachId) {
      this.expandedCoachId = null;
    } else {
      this.expandedCoachId = coachId;
    }
  }

  getFilteredCoaches(): Coach[] {
    if (!this.searchTerm) {
      return this.coaches;
    }
    
    const term = this.searchTerm.toLowerCase();
    return this.coaches.filter(coach => 
      coach.nomComplet.toLowerCase().includes(term) ||
      coach.specialiteCoach.toLowerCase().includes(term) ||
      coach.athletes.some(athlete => 
        athlete.nomComplet.toLowerCase().includes(term) ||
        athlete.specialiteAthlete.toLowerCase().includes(term)
      )
    );
  }

  getTotalAthletesCount(): number {
    return this.coaches.reduce((total, coach) => total + coach.athletes.length, 0);
  }

  private getHeaders(): HttpHeaders {
    const token = this.authService.getToken();
    return new HttpHeaders({
      'Authorization': `Bearer ${token}`,
      'Content-Type': 'application/json'
    });
  }

  refresh(): void {
    this.loadData();
  }

  viewAthleteDetails(athleteId: string): void {
    this.router.navigate(['/staff', 'espace-athlete-for-staff', athleteId]);
  }

  getProfileImageUrl(imageUrl: string | undefined): string {
    if (imageUrl && imageUrl.trim() !== '') {
      return imageUrl;
    }
    // Utiliser une image par défaut en ligne (avatar générique)
    return 'https://ui-avatars.com/api/?background=4a6cf7&color=fff&bold=true&length=2&name=' + encodeURIComponent('User');
  }
}