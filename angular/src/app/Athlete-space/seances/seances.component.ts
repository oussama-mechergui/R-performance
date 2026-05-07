// seances.component.ts - Improved version

import { Component, OnInit } from '@angular/core';
import { UserService } from '../../services/user.service';
import { Seance } from '../../models/seance.model';
import { Router } from '@angular/router';

@Component({
  selector: 'app-seances',
  templateUrl: './seances.component.html',
  styleUrls: ['./seances.component.css']
})
export class SeancesComponent implements OnInit {
  seances: Seance[] = [];
  filteredSeances: Seance[] = [];
  loading = false;
  athleteId: string | null = null;
  retryCount = 0;
  maxRetries = 3;
  
  // Pour le filtrage
  filterType: string = 'ALL';
  filterStatus: string = 'ALL';
  
  // Notification
  message: { text: string; type: 'success' | 'error' | 'info' } = { text: '', type: 'info' };

  constructor(
    private userService: UserService,
    private router: Router
  ) { }

  ngOnInit(): void {
    this.athleteId = this.userService.getCurrentUserId();
    console.log('Athlete ID:', this.athleteId);
    
    if (this.athleteId) {
      this.loadSeances();
    } else {
      // Try to get from localStorage directly
      const user = localStorage.getItem('user');
      if (user) {
        try {
          const parsedUser = JSON.parse(user);
          this.athleteId = parsedUser.id;
          console.log('Athlete ID from localStorage:', this.athleteId);
          if (this.athleteId) {
            this.loadSeances();
          } else {
            this.showMessage('Erreur: ID de l\'athlète introuvable. Veuillez vous reconnecter.', 'error');
            setTimeout(() => this.router.navigate(['/login']), 2000);
          }
        } catch (e) {
          console.error('Error parsing user from localStorage:', e);
          this.showMessage('Erreur: Session invalide. Veuillez vous reconnecter.', 'error');
          setTimeout(() => this.router.navigate(['/login']), 2000);
        }
      } else {
        this.showMessage('Erreur: ID de l\'athlète introuvable. Veuillez vous reconnecter.', 'error');
        setTimeout(() => this.router.navigate(['/login']), 2000);
      }
    }
  }

  loadSeances(): void {
    this.loading = true;
    console.log('Loading seances for athlete:', this.athleteId);
    
    // Use the existing endpoint /athletes/{id}/seances
    this.userService.getAthleteSeances(this.athleteId!).subscribe({
      next: (data) => {
        console.log('Seances loaded:', data);
        this.seances = data || [];
        this.applyFilters();
        this.loading = false;
        
        // If no seances found and retry count < max, retry
        if ((!data || data.length === 0) && this.retryCount < this.maxRetries) {
          this.retryCount++;
          console.log(`No seances found, retrying (${this.retryCount}/${this.maxRetries})...`);
          setTimeout(() => this.loadSeances(), 1000);
        } else {
          this.retryCount = 0;
        }
      },
      error: (error) => {
        console.error('Error loading seances:', error);
        this.loading = false;
        
        // More detailed error message
        if (error.status === 0) {
          this.showMessage('Erreur de connexion au serveur. Vérifiez que le backend est démarré.', 'error');
        } else if (error.status === 401) {
          this.showMessage('Session expirée. Veuillez vous reconnecter.', 'error');
          setTimeout(() => {
            this.userService.logout();
            this.router.navigate(['/login']);
          }, 2000);
        } else if (error.status === 403) {
          this.showMessage('Accès non autorisé à ces séances.', 'error');
        } else if (error.status === 404) {
          console.log('No seances found for this athlete (404)');
          this.seances = [];
          this.filteredSeances = [];
          this.showMessage('Aucune séance trouvée pour cet athlète.', 'info');
        } else {
          this.showMessage('Erreur lors du chargement des séances: ' + (error.error?.message || error.message), 'error');
        }
        
        // Retry on error if under max retries
        if (this.retryCount < this.maxRetries) {
          this.retryCount++;
          console.log(`Error loading seances, retrying (${this.retryCount}/${this.maxRetries})...`);
          setTimeout(() => this.loadSeances(), 1500);
        } else {
          this.retryCount = 0;
        }
      }
    });
  }

  applyFilters(): void {
    let filtered = [...this.seances];
    
    // Filtre par type
    if (this.filterType !== 'ALL') {
      filtered = filtered.filter(s => s.typeSeance === this.filterType);
    }
    
    // Filtre par statut
    if (this.filterStatus !== 'ALL') {
      const isCompleted = this.filterStatus === 'COMPLETED';
      filtered = filtered.filter(s => s.completed === isCompleted);
    }
    
    // Tri par date (plus récent d'abord)
    filtered.sort((a, b) => new Date(b.date).getTime() - new Date(a.date).getTime());
    
    this.filteredSeances = filtered;
  }

  onFilterChange(): void {
    this.applyFilters();
  }

  get seanceTypes(): string[] {
    const types = new Set(this.seances.map(s => s.typeSeance));
    return Array.from(types);
  }

  formatDate(date: Date | undefined): string {
    if (!date) return '-';
    try {
      return new Date(date).toLocaleDateString('fr-FR', {
        day: '2-digit',
        month: '2-digit',
        year: 'numeric'
      });
    } catch (e) {
      return '-';
    }
  }

  formatTime(heure: string | undefined): string {
    if (!heure) return '-';
    if (heure.includes(':')) {
      return heure;
    }
    return `${heure}:00`;
  }

  getIntensityColor(intensite: number | undefined): string {
    if (!intensite) return '#666';
    if (intensite < 30) return '#4caf50';
    if (intensite < 60) return '#ff9800';
    return '#f44336';
  }

  getExercisesString(exercices: string[] | undefined): string {
    if (!exercices || exercices.length === 0) return 'Aucun exercice';
    if (exercices.length <= 3) return exercices.join(', ');
    return `${exercices.slice(0, 3).join(', ')}... (+${exercices.length - 3})`;
  }

  getIntensityLabel(intensite: number | undefined): string {
    if (!intensite) return 'Non définie';
    if (intensite < 30) return 'Faible';
    if (intensite < 60) return 'Modérée';
    if (intensite < 80) return 'Élevée';
    return 'Maximale';
  }

  refreshSeances(): void {
    this.retryCount = 0;
    this.loadSeances();
    this.showMessage('Liste des séances mise à jour', 'info');
  }

  goBack(): void {
    this.router.navigate(['/athlete/athlete-profile']);
  }

  // ================= Notification =================
  showMessage(text: string, type: 'success' | 'error' | 'info' = 'info', duration = 4000): void {
    this.message = { text, type };
    setTimeout(() => this.clearMessage(), duration);
  }

  clearMessage(): void {
    this.message.text = '';
  }
}