// espace-athlete-for-staff.component.ts
import { Component, OnInit, OnDestroy } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { AuthService } from '../../services/auth.service';
import { DashboardService, AthleteDashboardData } from '../../services/dashboard.service';
import { ConseilService } from '../../services/conseil.service';
import { Dashboard, MesureTemporelle, Performance, Conseil } from '../../models/athlete-dashboard.model';
import { Chart, registerables, ChartConfiguration } from 'chart.js';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';

Chart.register(...registerables);

type PeriodPreset = '2weeks' | '1month' | '3months' | '6months' | '1year' | 'all';

@Component({
  selector: 'app-espace-athlete-for-staff',
  templateUrl: './espace-athlete-for-staff.component.html',
  styleUrls: ['./espace-athlete-for-staff.component.css']
})
export class EspaceAthleteForStaffComponent implements OnInit, OnDestroy {
  
  // Athlete data
  athleteId: string = '';
  athleteName: string = '';
  athleteSpecialty: string = '';
  athleteImageUrl: string = '';
  isLoading: boolean = true;
  error: string | null = null;
  
  // Dashboard data
  dashboardData: AthleteDashboardData | null = null;
  dashboard: Dashboard | null = null;
  mesures: MesureTemporelle[] = [];
  performances: Performance[] = [];
  conseils: Conseil[] = [];
  
  // View mode
  activeView: 'graphiques' | 'conseils' = 'graphiques';
  
  // Filtered data for charts
  filteredMesures: MesureTemporelle[] = [];
  filteredPerformances: Performance[] = [];
  
  // Period filter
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
  
  // Conseils filter
  conseilsStartDate: string = '';
  conseilsEndDate: string = '';
  conseilsFilterActive: boolean = false;
  conseilsFilterPreset: PeriodPreset = 'all';
  filteredConseils: Conseil[] = [];
  
  // Conseils CRUD (AJOUT, MODIFICATION ET SUPPRESSION)
  showConseilModal: boolean = false;
  editingConseil: Conseil | null = null;
  conseilFormData: {
    categorie: string;
    conseil: string;
    priorite: string;
    dateConseil: string;
  } = {
    categorie: '',
    conseil: '',
    priorite: 'Moyenne',
    dateConseil: new Date().toISOString().split('T')[0]
  };
  conseilFormErrors: {
    categorie: boolean;
    conseil: boolean;
    dateConseil: boolean;
  } = {
    categorie: false,
    conseil: false,
    dateConseil: false
  };
  
  // Delete confirmation modal
  showDeleteConfirm: boolean = false;
  conseilToDelete: Conseil | null = null;
  deleting: boolean = false;
  
  // Messages
  successMessage: string = '';
  errorMessage: string = '';
  infoMessage: string = '';
  
  // Get current staff ID from auth
  currentStaffId: string = '';
  
  // Chart data availability flags
  hasImcData: boolean = false;
  hasMgData: boolean = false;
  hasBlessureData: boolean = false;
  hasValeurAthleteData: boolean = false;
  
  // Charts
  private imcChart: Chart | null = null;
  private mgChart: Chart | null = null;
  private blessureChart: Chart | null = null;
  private valeurAthleteChart: Chart | null = null;
  
  // Chart section visibility
  showMedicalCharts: boolean = true;
  
  // Timer pour debounce le rendu des graphiques
  private renderTimeout: any = null;

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private http: HttpClient,
    private authService: AuthService,
    private dashboardService: DashboardService,
    private conseilService: ConseilService,
    private fb: FormBuilder
  ) {}

  ngOnInit(): void {
    // Get current staff ID
    this.currentStaffId = this.authService.getCurrentUserId() || '';
    
    this.route.params.subscribe(params => {
      this.athleteId = params['id'];
      if (this.athleteId) {
        this.loadAthleteData();
      } else {
        this.error = 'ID athlète non trouvé';
        this.isLoading = false;
      }
    });
  }

  ngOnDestroy(): void {
    this.destroyCharts();
    if (this.renderTimeout) {
      clearTimeout(this.renderTimeout);
    }
  }

  loadAthleteData(): void {
    this.isLoading = true;
    this.error = null;
    
    // Load athlete profile
    this.getAthleteProfile().subscribe({
      next: (athlete: any) => {
        this.athleteName = athlete.nomComplet || 'Athlète';
        this.athleteSpecialty = athlete.specialiteAthlete || '';
        this.athleteImageUrl = athlete.imageUrl || '';
        
        // Load complete dashboard
        this.dashboardService.getAthleteCompleteDashboard(this.athleteId, athlete).subscribe({
          next: (data: AthleteDashboardData) => {
            this.dashboardData = data;
            this.dashboard = data.dashboard;
            this.mesures = data.mesures || [];
            this.performances = data.performances || [];
            this.conseils = data.conseils || [];
            
            this.applyPeriodFilter();
            this.applyConseilsFilter();
            this.isLoading = false;
            
            // Render charts after data is loaded
            this.scheduleRenderCharts();
          },
          error: (err) => {
            console.error('Error loading dashboard:', err);
            this.error = 'Erreur lors du chargement des données';
            this.isLoading = false;
          }
        });
      },
      error: (err) => {
        console.error('Error loading athlete profile:', err);
        this.error = 'Erreur lors du chargement du profil';
        this.isLoading = false;
      }
    });
  }

  getAthleteProfile() {
    const headers = this.getHeaders();
    return this.http.get<any>(`http://localhost:8081/pfe/athletes/${this.athleteId}/details`, { headers });
  }

  private getHeaders(): HttpHeaders {
    const token = this.authService.getToken();
    return new HttpHeaders({
      'Authorization': `Bearer ${token}`,
      'Content-Type': 'application/json'
    });
  }

  // ===================== PERIOD FILTER METHODS =====================

  setPresetFilter(preset: PeriodPreset): void {
    this.selectedPreset = preset;
    this.isCustomRangeActive = false;
    this.customStartDate = '';
    this.customEndDate = '';
    this.applyPeriodFilter();
  }

  applyCustomDateRange(): void {
    if (this.customStartDate || this.customEndDate) {
      this.isCustomRangeActive = true;
      this.selectedPreset = 'all';
      this.applyPeriodFilter();
    }
  }

  clearCustomDateRange(): void {
    this.customStartDate = '';
    this.customEndDate = '';
    this.isCustomRangeActive = false;
    this.selectedPreset = 'all';
    this.applyPeriodFilter();
  }

  applyPeriodFilter(): void {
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

    // Filter mesures
    this.filteredMesures = this.mesures.filter(m => {
      const mesureDate = new Date(m.dateMesure);
      if (startDate && mesureDate < startDate) return false;
      if (endDate && mesureDate > endDate) return false;
      return true;
    }).sort((a, b) => new Date(a.dateMesure).getTime() - new Date(b.dateMesure).getTime());

    // Update data availability flags
    this.hasImcData = this.filteredMesures.some(m => m.imc && m.imc > 0);
    this.hasMgData = this.filteredMesures.some(m => m.pourcentageMG && m.pourcentageMG > 0);
    this.hasBlessureData = this.filteredMesures.some(m => m.donneesSpecifiques?.pourcentage_blessure && m.donneesSpecifiques.pourcentage_blessure > 0);
    this.hasValeurAthleteData = this.filteredMesures.some(m => m.donneesSpecifiques?.valeur_athlete && m.donneesSpecifiques.valeur_athlete > 0);
    
    // Re-render charts after filter change - use schedule for better performance
    this.scheduleRenderCharts();
  }

  // Schedule chart rendering with debounce to avoid multiple renders
  private scheduleRenderCharts(): void {
    if (this.renderTimeout) {
      clearTimeout(this.renderTimeout);
    }
    this.renderTimeout = setTimeout(() => {
      this.renderCharts();
    }, 100);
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

  // ===================== CONSEILS FILTER METHODS =====================

  setConseilsPresetFilter(preset: PeriodPreset): void {
    this.conseilsFilterPreset = preset;
    this.conseilsStartDate = '';
    this.conseilsEndDate = '';
    this.conseilsFilterActive = false;
    this.applyConseilsFilter();
  }

  applyConseilsCustomDateRange(): void {
    if (this.conseilsStartDate || this.conseilsEndDate) {
      this.conseilsFilterActive = true;
      this.conseilsFilterPreset = 'all';
      this.applyConseilsFilter();
    }
  }

  clearConseilsDateRange(): void {
    this.conseilsStartDate = '';
    this.conseilsEndDate = '';
    this.conseilsFilterActive = false;
    this.conseilsFilterPreset = 'all';
    this.applyConseilsFilter();
  }

  applyConseilsFilter(): void {
    let startDate: Date | null = null;
    let endDate: Date | null = null;

    if (this.conseilsFilterActive && (this.conseilsStartDate || this.conseilsEndDate)) {
      if (this.conseilsStartDate) {
        startDate = new Date(this.conseilsStartDate);
        startDate.setHours(0, 0, 0, 0);
      }
      if (this.conseilsEndDate) {
        endDate = new Date(this.conseilsEndDate);
        endDate.setHours(23, 59, 59, 999);
      }
    } else {
      const now = new Date();
      switch (this.conseilsFilterPreset) {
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

    this.filteredConseils = this.conseils.filter(c => {
      if (!c.dateConseil) return true;
      const conseilDate = new Date(c.dateConseil);
      if (startDate && conseilDate < startDate) return false;
      if (endDate && conseilDate > endDate) return false;
      return true;
    }).sort((a, b) => {
      const dateA = a.dateConseil ? new Date(a.dateConseil).getTime() : 0;
      const dateB = b.dateConseil ? new Date(b.dateConseil).getTime() : 0;
      return dateB - dateA;
    });
  }

  getConseilsDateRangeLabel(): string {
    if (this.conseilsFilterActive && (this.conseilsStartDate || this.conseilsEndDate)) {
      const start = this.conseilsStartDate ? this.formatDate(this.conseilsStartDate) : 'Début';
      const end = this.conseilsEndDate ? this.formatDate(this.conseilsEndDate) : 'Fin';
      return `${start} → ${end}`;
    } else {
      const option = this.periodOptions.find(o => o.value === this.conseilsFilterPreset);
      return option ? option.label : 'Tout l\'historique';
    }
  }

  // ===================== CHARTS METHODS =====================

  renderCharts(): void {
    // Only render if we're on the graphiques view
    if (this.activeView !== 'graphiques') {
      return;
    }
    
    // Destroy existing charts before recreating
    this.destroyCharts();

    const createChart = (canvasId: string, config: ChartConfiguration): Chart | null => {
      const canvas = document.getElementById(canvasId) as HTMLCanvasElement;
      if (!canvas) {
        return null;
      }
      try { 
        return new Chart(canvas, config); 
      }
      catch (e) { 
        console.error(`Chart error [${canvasId}]:`, e); 
        return null; 
      }
    };

    let chartsCreated = 0;

    // IMC Chart
    if (this.hasImcData && this.filteredMesures.length > 0) {
      const imcData = this.filteredMesures
        .filter(m => m.imc && m.imc > 0)
        .map(m => ({ 
          date: new Date(m.dateMesure).toLocaleDateString('fr-FR'), 
          value: Number(m.imc) 
        }));
      
      if (imcData.length > 0) {
        this.imcChart = createChart('imcChart', {
          type: 'line',
          data: { 
            labels: imcData.map(d => d.date), 
            datasets: [{ 
              label: 'IMC', 
              data: imcData.map(d => d.value), 
              borderColor: '#3b82f6', 
              backgroundColor: 'rgba(59,130,246,0.1)', 
              fill: true, 
              tension: 0.4,
              pointBackgroundColor: '#3b82f6',
              pointBorderColor: '#ffffff',
              pointBorderWidth: 2,
              pointRadius: 4,
              pointHoverRadius: 6
            }] 
          },
          options: { 
            responsive: true, 
            maintainAspectRatio: false,
            scales: {
              y: {
                beginAtZero: false,
                title: { display: true, text: 'IMC' }
              }
            },
            plugins: { 
              legend: { position: 'top' }, 
              title: { display: true, text: `Évolution de l'IMC (${this.getDateRangeLabel()})` } 
            } 
          }
        });
        chartsCreated++;
      }
    }

    // Masse Grasse Chart
    if (this.hasMgData && this.filteredMesures.length > 0) {
      const mgData = this.filteredMesures
        .filter(m => m.pourcentageMG && m.pourcentageMG > 0)
        .map(m => ({ 
          date: new Date(m.dateMesure).toLocaleDateString('fr-FR'), 
          value: Number(m.pourcentageMG) 
        }));
      
      if (mgData.length > 0) {
        this.mgChart = createChart('mgChart', {
          type: 'line',
          data: { 
            labels: mgData.map(d => d.date), 
            datasets: [{ 
              label: 'Masse Grasse (%)', 
              data: mgData.map(d => d.value), 
              borderColor: '#ef4444', 
              backgroundColor: 'rgba(239,68,68,0.1)', 
              fill: true, 
              tension: 0.4,
              pointBackgroundColor: '#ef4444',
              pointBorderColor: '#ffffff',
              pointBorderWidth: 2,
              pointRadius: 4,
              pointHoverRadius: 6
            }] 
          },
          options: { 
            responsive: true, 
            maintainAspectRatio: false,
            scales: {
              y: {
                beginAtZero: false,
                title: { display: true, text: 'Masse Grasse (%)' }
              }
            },
            plugins: { 
              legend: { position: 'top' }, 
              title: { display: true, text: `Évolution du % de Masse Grasse (${this.getDateRangeLabel()})` } 
            } 
          }
        });
        chartsCreated++;
      }
    }

    // Risque de blessure Chart
    if (this.hasBlessureData && this.filteredMesures.length > 0) {
      const blessureData = this.filteredMesures
        .filter(m => m.donneesSpecifiques?.pourcentage_blessure && m.donneesSpecifiques.pourcentage_blessure > 0)
        .map(m => ({ 
          date: new Date(m.dateMesure).toLocaleDateString('fr-FR'), 
          value: Number(m.donneesSpecifiques!.pourcentage_blessure)
        }));

      if (blessureData.length > 0) {
        this.blessureChart = createChart('blessureChart', {
          type: 'line',
          data: { 
            labels: blessureData.map(d => d.date), 
            datasets: [{ 
              label: 'Risque de Blessure (%)', 
              data: blessureData.map(d => d.value), 
              borderColor: '#ef4444', 
              backgroundColor: 'rgba(239,68,68,0.1)', 
              fill: true, 
              tension: 0.4,
              borderWidth: 2,
              pointBackgroundColor: '#ef4444',
              pointBorderColor: '#ffffff',
              pointBorderWidth: 2,
              pointRadius: 4,
              pointHoverRadius: 6
            }] 
          },
          options: { 
            responsive: true, 
            maintainAspectRatio: false, 
            scales: { 
              y: { 
                min: 0, 
                max: 100, 
                title: { display: true, text: 'Risque (%)' } 
              } 
            },
            plugins: { 
              legend: { position: 'top' }, 
              title: { display: true, text: `Évolution du Risque de Blessure (${this.getDateRangeLabel()})` },
              tooltip: { 
                callbacks: { 
                  label: (context) => {
                    let value = context.raw as number;
                    let niveau = value < 30 ? 'Faible' : (value < 60 ? 'Modéré' : 'Élevé');
                    return `Risque: ${value}% (${niveau})`;
                  }
                } 
              }
            } 
          }
        });
        chartsCreated++;
      }
    }

    // Valeur Athlète Chart
    if (this.hasValeurAthleteData && this.filteredMesures.length > 0) {
      const valeurAthleteData = this.filteredMesures
        .filter(m => m.donneesSpecifiques?.valeur_athlete && m.donneesSpecifiques.valeur_athlete > 0)
        .map(m => ({ 
          date: new Date(m.dateMesure).toLocaleDateString('fr-FR'), 
          value: Number(m.donneesSpecifiques!.valeur_athlete)
        }));
      
      if (valeurAthleteData.length > 0) {
        this.valeurAthleteChart = createChart('valeurAthleteChart', {
          type: 'line',
          data: { 
            labels: valeurAthleteData.map(d => d.date), 
            datasets: [{ 
              label: 'Valeur Athlète (0-100)', 
              data: valeurAthleteData.map(d => d.value), 
              borderColor: '#f59e0b', 
              backgroundColor: 'rgba(245,158,11,0.1)', 
              fill: true, 
              tension: 0.4,
              borderWidth: 2,
              pointBackgroundColor: '#f59e0b',
              pointBorderColor: '#ffffff',
              pointBorderWidth: 2,
              pointRadius: 4,
              pointHoverRadius: 6
            }] 
          },
          options: { 
            responsive: true, 
            maintainAspectRatio: false, 
            scales: { 
              y: { 
                min: 0, 
                max: 100, 
                title: { display: true, text: 'Score (0-100)' } 
              } 
            },
            plugins: { 
              legend: { position: 'top' }, 
              title: { display: true, text: `Évolution de la Valeur Athlète (${this.getDateRangeLabel()})` }
            } 
          }
        });
        chartsCreated++;
      }
    }
  }

  destroyCharts(): void {
    if (this.imcChart) { this.imcChart.destroy(); this.imcChart = null; }
    if (this.mgChart) { this.mgChart.destroy(); this.mgChart = null; }
    if (this.blessureChart) { this.blessureChart.destroy(); this.blessureChart = null; }
    if (this.valeurAthleteChart) { this.valeurAthleteChart.destroy(); this.valeurAthleteChart = null; }
  }

  toggleMedicalCharts(): void {
    this.showMedicalCharts = !this.showMedicalCharts;
    // Use scheduleRenderCharts to handle the rendering with a small delay
    this.scheduleRenderCharts();
  }

  // ===================== CONSEILS CRUD (AJOUT, MODIFICATION ET SUPPRESSION) =====================

  openAddConseilForm(): void {
    this.editingConseil = null;
    this.conseilFormData = {
      categorie: '',
      conseil: '',
      priorite: 'Moyenne',
      dateConseil: new Date().toISOString().split('T')[0]
    };
    this.conseilFormErrors = {
      categorie: false,
      conseil: false,
      dateConseil: false
    };
    this.showConseilModal = true;
  }

  openEditConseilForm(conseil: Conseil): void {
    this.editingConseil = conseil;
    this.conseilFormData = {
      categorie: conseil.list[0] || '',
      conseil: conseil.list[1] || '',
      priorite: conseil.list[2] || 'Moyenne',
      dateConseil: conseil.dateConseil ? new Date(conseil.dateConseil).toISOString().split('T')[0] : new Date().toISOString().split('T')[0]
    };
    this.conseilFormErrors = {
      categorie: false,
      conseil: false,
      dateConseil: false
    };
    this.showConseilModal = true;
  }

  closeConseilModal(): void {
    this.showConseilModal = false;
    this.editingConseil = null;
    this.conseilFormData = {
      categorie: '',
      conseil: '',
      priorite: 'Moyenne',
      dateConseil: new Date().toISOString().split('T')[0]
    };
    this.conseilFormErrors = {
      categorie: false,
      conseil: false,
      dateConseil: false
    };
  }

  validateConseilForm(): boolean {
    let isValid = true;
    this.conseilFormErrors = {
      categorie: false,
      conseil: false,
      dateConseil: false
    };
    
    if (!this.conseilFormData.categorie.trim()) {
      this.conseilFormErrors.categorie = true;
      isValid = false;
    }
    
    if (!this.conseilFormData.conseil.trim()) {
      this.conseilFormErrors.conseil = true;
      isValid = false;
    }
    
    if (!this.conseilFormData.dateConseil) {
      this.conseilFormErrors.dateConseil = true;
      isValid = false;
    }
    
    return isValid;
  }

  saveConseil(): void {
    if (!this.validateConseilForm()) {
      return;
    }

    const conseilData: any = {
      list: [this.conseilFormData.categorie, this.conseilFormData.conseil, this.conseilFormData.priorite],
      athlete: { id: this.athleteId },
      staffMedical: { id: this.currentStaffId },
      dateConseil: new Date(this.conseilFormData.dateConseil)
    };

    if (this.editingConseil) {
      // Update existing conseil
      this.conseilService.updateConseil(this.editingConseil.idConseil!, conseilData).subscribe({
        next: () => {
          this.refreshConseils();
          this.closeConseilModal();
          this.showSuccessMessage('Conseil modifié avec succès !');
        },
        error: (err) => {
          console.error('Error updating conseil:', err);
          this.showErrorMessage('Erreur lors de la mise à jour du conseil');
        }
      });
    } else {
      // Add new conseil
      this.conseilService.addConseil(conseilData).subscribe({
        next: () => {
          this.refreshConseils();
          this.closeConseilModal();
          this.showSuccessMessage('Conseil ajouté avec succès !');
        },
        error: (err) => {
          console.error('Error adding conseil:', err);
          this.showErrorMessage('Erreur lors de l\'ajout du conseil');
        }
      });
    }
  }

  // Nouvelle méthode: Ouvrir la confirmation de suppression
  openDeleteConfirm(conseil: Conseil, event: Event): void {
    event.stopPropagation();
    this.conseilToDelete = conseil;
    this.showDeleteConfirm = true;
  }

  // Nouvelle méthode: Annuler la suppression
  cancelDelete(): void {
    this.showDeleteConfirm = false;
    this.conseilToDelete = null;
    this.deleting = false;
  }

  // Nouvelle méthode: Confirmer la suppression
  confirmDelete(): void {
    if (!this.conseilToDelete || !this.conseilToDelete.idConseil) {
      this.cancelDelete();
      return;
    }
    
    this.deleting = true;
    const id = this.conseilToDelete.idConseil;
    
    this.conseilService.deleteConseil(id).subscribe({
      next: () => {
        this.refreshConseils();
        this.cancelDelete();
        this.showSuccessMessage('Conseil supprimé avec succès !');
      },
      error: (err) => {
        console.error('Error deleting conseil:', err);
        this.showErrorMessage('Erreur lors de la suppression du conseil');
        this.deleting = false;
        this.showDeleteConfirm = false;
      }
    });
  }

  // Méthodes pour les messages
  showSuccessMessage(message: string): void {
    this.successMessage = message;
    setTimeout(() => {
      this.successMessage = '';
    }, 3000);
  }

  showErrorMessage(message: string): void {
    this.errorMessage = message;
    setTimeout(() => {
      this.errorMessage = '';
    }, 3000);
  }

  clearMessages(): void {
    this.successMessage = '';
    this.errorMessage = '';
    this.infoMessage = '';
  }

  refreshConseils(): void {
    this.conseilService.getConseilsByAthleteId(this.athleteId).subscribe({
      next: (conseils) => {
        this.conseils = conseils;
        this.applyConseilsFilter();
      },
      error: (err) => {
        console.error('Error refreshing conseils:', err);
        this.loadConseilsFromDashboard();
      }
    });
  }

  loadConseilsFromDashboard(): void {
    this.dashboardService.getAthleteCompleteDashboard(this.athleteId).subscribe({
      next: (data: AthleteDashboardData) => {
        this.conseils = data.conseils || [];
        this.applyConseilsFilter();
      },
      error: (err) => console.error('Error reloading dashboard:', err)
    });
  }

  // ===================== UI HELPERS =====================

  setActiveView(view: 'graphiques' | 'conseils'): void {
    this.activeView = view;
    this.clearMessages();
    if (view === 'graphiques') {
      // When switching back to graphiques, ensure charts are rendered
      // Reset the filtered mesures to ensure fresh data
      this.applyPeriodFilter();
      // Use scheduleRenderCharts for proper rendering
      this.scheduleRenderCharts();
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
      const d = new Date(date);
      return d.toLocaleDateString('fr-FR', { day: '2-digit', month: '2-digit', year: 'numeric' });
    }
    catch { return String(date); }
  }

  goBack(): void {
    this.router.navigate(['/staff/staff-athletes-by-coach']);
  }

  getDefaultAvatar(): string {
    return 'https://ui-avatars.com/api/?background=4a6cf7&color=fff&bold=true&length=2&name=' + encodeURIComponent(this.athleteName || 'A');
  }
}