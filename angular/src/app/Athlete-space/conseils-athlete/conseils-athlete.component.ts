// conseils-athlete.component.ts
import { Component, OnInit, OnDestroy } from '@angular/core';
import { UserService } from '../../services/user.service';
import { AuthService } from '../../services/auth.service';
import { DashboardService } from '../../services/dashboard.service';
import { Conseil } from '../../models/athlete-dashboard.model';
import { Subscription } from 'rxjs';

type PeriodPreset = '2weeks' | '1month' | '3months' | '6months' | '1year' | 'all';

@Component({
  selector: 'app-conseils-athlete',
  templateUrl: './conseils-athlete.component.html',
  styleUrls: ['./conseils-athlete.component.css']
})
export class ConseilsAthleteComponent implements OnInit, OnDestroy {
  athleteId: string = '';
  conseils: Conseil[] = [];
  filteredConseils: Conseil[] = [];
  isLoading: boolean = true;
  error: string | null = null;
  
  // Filtres
  selectedPreset: PeriodPreset = 'all';
  customStartDate: string = '';
  customEndDate: string = '';
  isCustomRangeActive: boolean = false;
  
  periodOptions: { value: PeriodPreset; label: string }[] = [
    { value: '2weeks', label: '2 semaines' },
    { value: '1month', label: '1 mois' },
    { value: '3months', label: '3 mois' },
    { value: '6months', label: '6 mois' },
    { value: '1year', label: '1 an' },
    { value: 'all', label: 'Tout' }
  ];
  
  private subscriptions: Subscription[] = [];

  constructor(
    private authService: AuthService,
    private userService: UserService,
    private dashboardService: DashboardService
  ) {}

  ngOnInit(): void {
    this.loadAthleteIdAndConseils();
  }

  ngOnDestroy(): void {
    this.subscriptions.forEach(sub => sub.unsubscribe());
  }

  loadAthleteIdAndConseils(): void {
    const currentUser = this.authService.getCurrentUser();
    
    if (!currentUser || !currentUser.id) {
      this.error = 'Utilisateur non connecté';
      this.isLoading = false;
      return;
    }
    
    this.athleteId = currentUser.id;
    this.loadConseils();
  }

  loadConseils(): void {
    this.isLoading = true;
    this.error = null;
    
    const conseilSub = this.dashboardService.getConseilsByAthleteId(this.athleteId).subscribe({
      next: (data: Conseil[]) => {
        console.log('Conseils reçus:', data);
        this.conseils = data || [];
        this.applyFilter();
        this.isLoading = false;
      },
      error: (err) => {
        console.error('Erreur lors du chargement des conseils:', err);
        this.error = 'Impossible de charger les conseils';
        this.isLoading = false;
      }
    });
    
    this.subscriptions.push(conseilSub);
  }

  // Méthodes de filtrage
  setPresetFilter(preset: PeriodPreset): void {
    this.selectedPreset = preset;
    this.isCustomRangeActive = false;
    this.customStartDate = '';
    this.customEndDate = '';
    this.applyFilter();
  }

  applyCustomDateRange(): void {
    if (this.customStartDate || this.customEndDate) {
      this.isCustomRangeActive = true;
      this.selectedPreset = 'all';
      this.applyFilter();
    }
  }

  clearCustomDateRange(): void {
    this.customStartDate = '';
    this.customEndDate = '';
    this.isCustomRangeActive = false;
    this.selectedPreset = 'all';
    this.applyFilter();
  }

  applyFilter(): void {
    let startDate: Date | null = null;
    let endDate: Date | null = null;

    if (this.isCustomRangeActive && (this.customStartDate || this.customEndDate)) {
      if (this.customStartDate) {
        startDate = new Date(this.customStartDate);
        startDate.setHours(0, 0, 0, 0);
      }
      if (this.customEndDate) {
        endDate = new Date(this.customEndDate);
        endDate.setHours(23, 59, 59, 999);
      }
    } else {
      const now = new Date();
      switch (this.selectedPreset) {
        case '2weeks':
          startDate = new Date(now);
          startDate.setDate(now.getDate() - 14);
          break;
        case '1month':
          startDate = new Date(now);
          startDate.setMonth(now.getMonth() - 1);
          break;
        case '3months':
          startDate = new Date(now);
          startDate.setMonth(now.getMonth() - 3);
          break;
        case '6months':
          startDate = new Date(now);
          startDate.setMonth(now.getMonth() - 6);
          break;
        case '1year':
          startDate = new Date(now);
          startDate.setFullYear(now.getFullYear() - 1);
          break;
        case 'all':
        default:
          startDate = null;
          break;
      }
    }

    this.filteredConseils = this.conseils.filter(conseil => {
      if (!conseil.dateConseil) return true;
      const conseilDate = new Date(conseil.dateConseil);
      if (startDate && conseilDate < startDate) return false;
      if (endDate && conseilDate > endDate) return false;
      return true;
    }).sort((a, b) => {
      const dateA = a.dateConseil ? new Date(a.dateConseil).getTime() : 0;
      const dateB = b.dateConseil ? new Date(b.dateConseil).getTime() : 0;
      return dateB - dateA;
    });
  }

  getDateRangeLabel(): string {
    if (this.isCustomRangeActive && (this.customStartDate || this.customEndDate)) {
      const start = this.customStartDate ? this.formatDate(this.customStartDate) : 'Début';
      const end = this.customEndDate ? this.formatDate(this.customEndDate) : 'Fin';
      return `${start} → ${end}`;
    } else {
      const option = this.periodOptions.find(o => o.value === this.selectedPreset);
      return option ? option.label : 'Tout l\'historique';
    }
  }

  getPriorityClass(priority: string): string {
    switch (priority?.toLowerCase()) {
      case 'haute': return 'priority-high';
      case 'moyenne': return 'priority-medium';
      case 'basse': return 'priority-low';
      default: return 'priority-medium';
    }
  }

  formatDate(date: any): string {
    if (!date) return 'N/A';
    try { 
      return new Date(date).toLocaleDateString('fr-FR', { 
        day: '2-digit', 
        month: '2-digit', 
        year: 'numeric' 
      }); 
    }
    catch { 
      return String(date); 
    }
  }

  formatDateTime(date: any): string {
    if (!date) return 'N/A';
    try { 
      return new Date(date).toLocaleDateString('fr-FR', { 
        day: '2-digit', 
        month: '2-digit', 
        year: 'numeric', 
        hour: '2-digit', 
        minute: '2-digit' 
      }); 
    }
    catch { 
      return String(date); 
    }
  }

  refresh(): void {
    this.loadConseils();
  }
}