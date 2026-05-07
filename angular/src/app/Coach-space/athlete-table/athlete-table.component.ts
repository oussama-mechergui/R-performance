// athlete-table.component.ts
import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { Router } from '@angular/router';
import { UserService } from '../../services/user.service';
import { Athlete } from '../../models/athlete.model';

@Component({
  selector: 'app-athlete-table',
  templateUrl: './athlete-table.component.html',
  styleUrls: ['./athlete-table.component.css']
})
export class AthleteTableComponent implements OnInit {
  athletes: Athlete[] = [];
  loading = false;
  coachId: string | null = null;

  constructor(
    private userService: UserService,
    private router: Router,
    private cdr: ChangeDetectorRef  // Add ChangeDetectorRef to force change detection
  ) { }

  ngOnInit(): void {
    this.coachId = this.userService.getCurrentUserId();
    if (this.coachId) {
      this.loadAthletes();
    }
  }

  loadAthletes(): void {
    this.loading = true;
    console.log('Loading athletes for coach:', this.coachId);
    
    this.userService.getAthletesByCoachId(this.coachId!).subscribe({
      next: (data: any) => {
        console.log('Athletes data received:', data);
        
        // Handle both array and object responses
        let athletesData = Array.isArray(data) ? data : (data as any[] || []);
        
        // Map the data to ensure all required fields are present
        this.athletes = athletesData.map(item => ({
          id: item.id,
          nomComplet: item.nomComplet || 'Nom non disponible',
          email: item.email || 'Email non disponible',
          specialiteAthlete: item.specialiteAthlete || 'Spécialité non définie',
          codeAthlete: item.codeAthlete,
          coachId: item.coachId,
          imageUrl: item.imageUrl,
          imagePublicId: item.imagePublicId,
          active: item.active !== undefined ? item.active : true,
          verifie: item.verifie !== undefined ? item.verifie : true,
          motDePass: item.motDePass || ''
        }));
        
        this.loading = false;
        
        // Force change detection to update the view immediately
        this.cdr.detectChanges();
        
        console.log('Athletes loaded:', this.athletes.length);
        console.log('Athletes with images:', this.athletes.filter(a => a.imageUrl).length);
      },
      error: (error) => {
        console.error('Error loading athletes:', error);
        this.loading = false;
        this.cdr.detectChanges();
        // Show user-friendly error message
        alert('Erreur lors du chargement des athlètes. Veuillez réessayer.');
      }
    });
  }

  viewAthleteDetails(athleteId: string | undefined): void {
    if (athleteId) {
      console.log('Navigating with athlete ID:', athleteId);
      this.router.navigate(['/athlete-sapce-forCoach', athleteId]);
    }
  }

  getInitials(name: string): string {
    if (!name || name === 'Nom non disponible') return '?';
    return name
      .split(' ')
      .map(n => n[0])
      .join('')
      .toUpperCase()
      .substring(0, 2);
  }

  /**
   * Handle image loading error - fallback to initials
   */
  onImageError(athlete: Athlete): void {
    athlete.imageUrl = undefined;
    // Force change detection to update the view
    this.cdr.detectChanges();
  }

  trackByAthleteId(index: number, athlete: Athlete): string {
    return athlete.id || index.toString();
  }
}