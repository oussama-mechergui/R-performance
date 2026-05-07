import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router, NavigationEnd } from '@angular/router';
import { UserService } from '../../services/user.service';
import { Athlete } from '../../models/athlete.model';
import { filter } from 'rxjs/operators';

@Component({
  selector: 'app-athlete-sapce-for-coach-layout',
  templateUrl: './athlete-sapce-for-coach-layout.component.html',
  styleUrls: ['./athlete-sapce-for-coach-layout.component.css']
})
export class AthleteSapceForCoachLayoutComponent implements OnInit {
  athleteId: string | null = null;
  athlete: Athlete | null = null;
  loading = false;
  sidebarCollapsed = false;
  currentRoute: string = 'dashboard';

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private userService: UserService
  ) {
    // Track route changes
    this.router.events.pipe(
      filter(event => event instanceof NavigationEnd)
    ).subscribe((event: any) => {
      this.updateCurrentRoute(event.url);
    });
  }

  ngOnInit(): void {
    // Récupérer l'ID depuis les paramètres de route
    this.route.paramMap.subscribe(params => {
      this.athleteId = params.get('id');
      console.log('Layout received athlete ID:', this.athleteId);
      
      if (this.athleteId) {
        this.loadAthleteInfo();
      }
    });

    // Initial route
    this.updateCurrentRoute(this.router.url);
  }

  updateCurrentRoute(url: string): void {
    if (url.includes('/athlete-dashboard')) {
      this.currentRoute = 'athlete-dashboard';
    } else if (url.includes('/gestion-seance')) {
      this.currentRoute = 'gestion-seance';
    } else if (url.includes('/rapport')) {
      this.currentRoute = 'rapport';
    } else {
      this.currentRoute = 'athlete-dashboard';
    }
  }

  getCurrentRoute(): string {
    return this.currentRoute;
  }

  loadAthleteInfo(): void {
    this.loading = true;
    this.userService.getAthleteProfile(this.athleteId!).subscribe({
      next: (data) => {
        console.log('Athlete data loaded:', data);
        this.athlete = data;
        // The athlete data should already contain the imageUrl from the backend
        // No need to call loadUserDetails() which causes 401 error
        this.loading = false;
      },
      error: (error) => {
        console.error('Error loading athlete:', error);
        this.loading = false;
        // Try to get from user service as fallback
        this.loadAthleteFromUserService();
      }
    });
  }

  // Fallback method to load athlete data from users collection
  loadAthleteFromUserService(): void {
    // Get the current user (coach) and try to find athlete from athletes list
    const currentUserId = this.userService.getCurrentUserId();
    if (currentUserId) {
      this.userService.getAthletesByCoachId(currentUserId).subscribe({
        next: (athletes) => {
          const foundAthlete = athletes.find(a => a.id === this.athleteId);
          if (foundAthlete) {
            this.athlete = foundAthlete;
          } else {
            // Create a minimal athlete object to avoid null errors
            this.athlete = {
              id: this.athleteId || '',
              nomComplet: 'Athlète',
              email: '',
              motDePass: '',
              active: true,
              verifie: true,
              specialiteAthlete: 'Non spécifié'
            };
          }
        },
        error: () => {
          // Create a fallback athlete
          this.athlete = {
            id: this.athleteId || '',
            nomComplet: 'Athlète',
            email: '',
            motDePass: '',
            active: true,
            verifie: true,
            specialiteAthlete: 'Non spécifié'
          };
        }
      });
    }
  }

  getInitials(name: string | null | undefined): string {
    // Check if name is null, undefined, or empty
    if (!name || name.trim() === '') {
      return '?';
    }
    
    try {
      return name
        .split(' ')
        .map(n => n[0])
        .join('')
        .toUpperCase()
        .substring(0, 2);
    } catch (error) {
      console.error('Error getting initials for name:', name, error);
      return '?';
    }
  }

  /**
   * Handle avatar image loading error - fallback to initials
   */
  onAvatarImageError(): void {
    if (this.athlete) {
      this.athlete.imageUrl = undefined;
    }
  }

  toggleSidebar(): void {
    this.sidebarCollapsed = !this.sidebarCollapsed;
  }

  logout(): void {
    this.userService.logout();
    this.router.navigate(['/login']);
  }

  goBackToAthletes(): void {
    this.router.navigate(['/coach/athlete-table']);
  }
}