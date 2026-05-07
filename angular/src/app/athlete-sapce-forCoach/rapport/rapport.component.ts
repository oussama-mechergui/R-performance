// rapport.component.ts
import { Component, OnInit, OnDestroy, AfterViewInit, ChangeDetectorRef } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { UserService } from '../../services/user.service';
import { RapportService } from '../../services/rapport.service';
import { DashboardService, AthleteDashboardData } from '../../services/dashboard.service';
import { Rapport, GraphData } from '../../models/rapport.model';
import Chart from 'chart.js/auto';
import { Subscription } from 'rxjs';

type PeriodPreset = '2weeks' | '1month' | '3months' | '6months' | '1year' | 'all';

@Component({
  selector: 'app-rapport',
  templateUrl: './rapport.component.html',
  styleUrls: ['./rapport.component.css']
})
export class RapportComponent implements OnInit, OnDestroy, AfterViewInit {
  athleteId: string = '';
  athleteData: any = null;
  dashboardData: AthleteDashboardData = {
    athlete: null,
    dashboard: null,
    mesures: [],
    performances: [],
    conseils: []
  };
  
  // États
  loading: boolean = false;
  generating: boolean = false;
  deleting: boolean = false;
  errorMessage: string = '';
  successMessage: string = '';
  infoMessage: string = '';
  
  // Données pour les graphiques - stockées séparément
  allMesures: any[] = [];
  allPerformances: any[] = [];
  filteredMesures: any[] = [];
  filteredPerformances: any[] = [];
  
  // Période filter (pour filtrer la liste DES RAPPORTS, pas le contenu)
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
  
  // Rapports - avec filtrage
  allRapports: Rapport[] = [];
  filteredRapports: Rapport[] = [];
  rapportSelectionne: Rapport | null = null;
  rapportToDelete: Rapport | null = null;
  showDeleteConfirm: boolean = false;
  
  // Formulaire
  rapportForm: FormGroup;
  
  periodes = [
    { value: '7J', label: '7 derniers jours' },
    { value: '30J', label: '30 derniers jours' },
    { value: '3M', label: '3 derniers mois' },
    { value: '6M', label: '6 derniers mois' },
    { value: '1A', label: '1 derniere annee' },
    { value: 'COMPLET', label: 'Toutes les donnees' }
  ];
  
  typesRapport = [
    { value: 'PDF', label: 'PDF', icon: 'bi-file-pdf' },
    { value: 'WORD', label: 'Word', icon: 'bi-file-word' }
  ];
  
  // Charts
  private imcChart: Chart | null = null;
  private mgChart: Chart | null = null;
  private blessureChart: Chart | null = null;
  private vmaChart: Chart | null = null;
  private vo2maxChart: Chart | null = null;
  private valeurAthleteChart: Chart | null = null;
  private distributionChart: Chart<'doughnut'> | null = null;
  private plisChart: Chart | null = null;
  private mensurationsChart: Chart | null = null;
  
  // Basketball charts
  private basketballShootingChart: Chart | null = null;
  private basketballAdvancedMetricsChart: Chart | null = null;
  private basketballPerGameStatsChart: Chart | null = null;
  
  // Chart data availability flags
  hasImcData: boolean = false;
  hasMgData: boolean = false;
  hasBlessureData: boolean = false;
  hasVMAData: boolean = false;
  hasVO2MaxData: boolean = false;
  hasValeurAthleteData: boolean = false;
  
  private subscriptions: Subscription[] = [];
  private renderTimeout: any = null;

  constructor(
    private route: ActivatedRoute,
    private fb: FormBuilder,
    private userService: UserService,
    private rapportService: RapportService,
    private dashboardService: DashboardService,
    private cdr: ChangeDetectorRef
  ) {
    const today = new Date();
    const thirtyDaysAgo = new Date();
    thirtyDaysAgo.setDate(today.getDate() - 30);
    
    this.rapportForm = this.fb.group({
      typeRapport: ['PDF', Validators.required],
      periode: ['30J', Validators.required],
      dateDebut: [this.formatDate(thirtyDaysAgo)],
      dateFin: [this.formatDate(today)]
    });
  }

  ngOnInit(): void {
    this.route.parent?.paramMap.subscribe(params => {
      this.athleteId = params.get('id') || '';
      console.log('Rapport component for athlete ID:', this.athleteId);
      
      if (this.athleteId) {
        this.loadAthleteData();
        this.loadDashboardData();
        this.loadAllRapports();
      }
    });
  }

  ngAfterViewInit(): void {}

  ngOnDestroy(): void {
    if (this.renderTimeout) {
      clearTimeout(this.renderTimeout);
    }
    this.destroyCharts();
    this.subscriptions.forEach(sub => sub.unsubscribe());
  }

  loadAthleteData(): void {
    const sub = this.userService.getAthleteProfile(this.athleteId).subscribe({
      next: (data) => {
        this.athleteData = data;
        this.cdr.detectChanges();
      },
      error: (err) => {
        console.error('Error loading athlete:', err);
      }
    });
    this.subscriptions.push(sub);
  }

  loadDashboardData(): void {
    if (!this.athleteId) return;
    
    const sub = this.dashboardService.getAthleteCompleteDashboard(this.athleteId, this.athleteData)
      .subscribe({
        next: (data) => {
          this.dashboardData = data;
          // Stocker toutes les données originales
          this.allMesures = [...(data.mesures || [])];
          this.allPerformances = [...(data.performances || [])];
          this.filteredMesures = [...this.allMesures];
          this.filteredPerformances = [...this.allPerformances];
          this.cdr.detectChanges();
        },
        error: (err) => {
          console.error('Error loading dashboard:', err);
        }
      });
    this.subscriptions.push(sub);
  }

  loadAllRapports(): void {
    if (!this.athleteId) return;
    
    this.loading = true;
    const sub = this.rapportService.getRapportsByAthleteId(this.athleteId).subscribe({
      next: (data) => {
        this.allRapports = data;
        this.applyRapportFilter(); // Filtrer les rapports selon la période sélectionnée
        this.loading = false;
        if (this.filteredRapports.length > 0) {
          this.infoMessage = `${this.filteredRapports.length} rapport(s) chargé(s)`;
          setTimeout(() => this.infoMessage = '', 3000);
        }
        this.cdr.detectChanges();
      },
      error: (err) => {
        console.error('Error loading rapports:', err);
        this.errorMessage = 'Erreur lors du chargement des rapports';
        this.loading = false;
        this.cdr.detectChanges();
      }
    });
    this.subscriptions.push(sub);
  }

  // ========== FILTRAGE DES RAPPORTS (pas du contenu) ==========
  
  setPresetFilter(preset: PeriodPreset): void {
    this.selectedPreset = preset;
    this.isCustomRangeActive = false;
    this.customStartDate = '';
    this.customEndDate = '';
    this.applyRapportFilter();
  }

  applyCustomDateRange(): void {
    if (this.customStartDate || this.customEndDate) {
      this.isCustomRangeActive = true;
      this.selectedPreset = 'all';
      this.applyRapportFilter();
    }
  }

  clearCustomDateRange(): void {
    this.customStartDate = '';
    this.customEndDate = '';
    this.isCustomRangeActive = false;
    this.selectedPreset = 'all';
    this.applyRapportFilter();
  }

  applyRapportFilter(): void {
    let startDate: Date | null = null;
    let endDate: Date | null = null;
    const now = new Date();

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

    // Filtrer les rapports par date de génération
    this.filteredRapports = this.allRapports.filter(rapport => {
      const rapportDate = new Date(rapport.dateGeneration);
      if (startDate && rapportDate < startDate) return false;
      if (endDate && rapportDate > endDate) return false;
      return true;
    }).sort((a, b) => new Date(b.dateGeneration).getTime() - new Date(a.dateGeneration).getTime());

    console.log(`Rapports filtrés: ${this.filteredRapports.length} sur ${this.allRapports.length}`);
    this.cdr.detectChanges();
  }

  getDateRangeLabel(): string {
    if (this.isCustomRangeActive && (this.customStartDate || this.customEndDate)) {
      const start = this.customStartDate ? this.formatDateDisplay(this.customStartDate) : 'Début';
      const end = this.customEndDate ? this.formatDateDisplay(this.customEndDate) : 'Fin';
      return `${start} → ${end}`;
    } else {
      const option = this.periodOptions.find(o => o.value === this.selectedPreset);
      return option ? option.label : 'Tous les rapports';
    }
  }

  // ========== GÉNÉRATION DE RAPPORT AVEC PÉRIODE CORRECTE ==========

  genererRapport(): void {
    if (!this.athleteId) {
      this.errorMessage = 'ID athlète manquant';
      return;
    }

    if (this.rapportForm.invalid) {
      this.errorMessage = 'Veuillez remplir tous les champs requis';
      return;
    }

    this.generating = true;
    this.errorMessage = '';
    this.successMessage = '';

    const typeRapport = this.rapportForm.get('typeRapport')?.value;
    const periode = this.rapportForm.get('periode')?.value;

    let observable;

    switch (periode) {
      case '7J':
      case '30J':
      case '3M':
      case '6M':
      case '1A':
        observable = this.rapportService.genererRapportParPeriode(
          this.athleteId, 
          typeRapport, 
          periode
        );
        break;
        
      case 'COMPLET':
        observable = this.rapportService.genererRapportComplet(
          this.athleteId,
          typeRapport
        );
        break;
        
      default:
        this.errorMessage = 'Période non valide';
        this.generating = false;
        return;
    }

    const sub = observable.subscribe({
      next: (rapport) => {
        // Générer les graphiques avec les données FILTRÉES selon la période du rapport
        const graphiquesData = this.genererGraphiquesPourRapportAvecPeriode(rapport.dateDebut, rapport.dateFin);
        const statsData = this.calculerStatistiquesGlobalesAvecPeriode(rapport.dateDebut, rapport.dateFin);
        
        const rapportComplet: Rapport = {
          ...rapport,
          graphiques: graphiquesData,
          statistiquesGlobales: statsData
        };
        
        this.successMessage = `Rapport ${typeRapport} généré avec succès !`;
        this.loadAllRapports(); // Recharger la liste des rapports
        this.rapportSelectionne = rapportComplet;
        this.generating = false;
        this.cdr.detectChanges();
        
        this.scheduleChartRender();
      },
      error: (err) => {
        console.error('Error generating rapport:', err);
        this.errorMessage = err.error?.message || 'Erreur lors de la génération du rapport';
        this.generating = false;
        this.cdr.detectChanges();
      }
    });
    this.subscriptions.push(sub);
  }

  /**
   * Vérifie si un tableau a des valeurs non-nulles (utile pour plis et mensurations)
   */
  private hasValidNonZeroValues(field: any): boolean {
    if (!field) return false;
    
    let values: number[] = [];
    if (Array.isArray(field)) {
      values = field as number[];
    } else if (typeof field === 'string') {
      try {
        const parsed = JSON.parse(field);
        if (Array.isArray(parsed)) {
          values = parsed.map(v => typeof v === 'number' ? v : parseFloat(v)).filter(v => !isNaN(v));
        }
      } catch {
        values = field.split(',').map(v => parseFloat(v.trim())).filter(v => !isNaN(v));
      }
    }
    
    return values.some(v => v > 0);
  }

  // Générer les graphiques avec une période spécifique (pour la génération de rapport)
  private genererGraphiquesPourRapportAvecPeriode(dateDebut: Date, dateFin: Date): any {
    // Filtrer les données selon la période du rapport
    const periodMesures = this.allMesures.filter(m => {
      const mesureDate = new Date(m.dateMesure);
      return mesureDate >= new Date(dateDebut) && mesureDate <= new Date(dateFin);
    }).sort((a, b) => new Date(a.dateMesure).getTime() - new Date(b.dateMesure).getTime());

    const periodPerformances = this.allPerformances.filter(p => {
      const perfDate = new Date(p.date);
      return perfDate >= new Date(dateDebut) && perfDate <= new Date(dateFin);
    }).sort((a, b) => new Date(a.date).getTime() - new Date(b.date).getTime());

    const graphiques: any = {};

    // IMC
    const imcData = periodMesures
      .filter(m => m.imc && m.imc > 0)
      .map(m => ({ 
        date: new Date(m.dateMesure).toLocaleDateString('fr-FR', { day: '2-digit', month: 'short' }), 
        value: m.imc 
      }));
    
    if (imcData.length > 0) {
      graphiques.evolutionIMC = {
        labels: imcData.map(d => d.date),
        datasets: [{
          label: 'IMC',
          data: imcData.map(d => d.value),
          borderColor: '#3b82f6',
          backgroundColor: 'rgba(59,130,246,0.1)',
          fill: true,
          tension: 0.4
        }]
      };
    }

    // Masse Grasse
    const mgData = periodMesures
      .filter(m => m.pourcentageMG && m.pourcentageMG > 0)
      .map(m => ({ 
        date: new Date(m.dateMesure).toLocaleDateString('fr-FR', { day: '2-digit', month: 'short' }), 
        value: m.pourcentageMG 
      }));
    
    if (mgData.length > 0) {
      graphiques.evolutionMG = {
        labels: mgData.map(d => d.date),
        datasets: [{
          label: 'Masse Grasse (%)',
          data: mgData.map(d => d.value),
          borderColor: '#ef4444',
          backgroundColor: 'rgba(239,68,68,0.1)',
          fill: true,
          tension: 0.4
        }]
      };
    }

    // Risque Blessure
    const blessureData = periodMesures
      .filter(m => m.donneesSpecifiques?.pourcentage_blessure && m.donneesSpecifiques.pourcentage_blessure > 0)
      .map(m => ({ 
        date: new Date(m.dateMesure).toLocaleDateString('fr-FR', { day: '2-digit', month: 'short' }), 
        value: m.donneesSpecifiques.pourcentage_blessure 
      }));
    
    if (blessureData.length > 0) {
      graphiques.evolutionBlessure = {
        labels: blessureData.map(d => d.date),
        datasets: [{
          label: 'Risque de Blessure (%)',
          data: blessureData.map(d => d.value),
          borderColor: '#ef4444',
          backgroundColor: 'rgba(239,68,68,0.1)',
          fill: true,
          tension: 0.4
        }]
      };
    }

    // VMA
    const vmaData = periodPerformances
      .filter(p => p.indicateursSpecifiques?.['vma'] && p.indicateursSpecifiques['vma'] > 0)
      .map(p => ({ 
        date: new Date(p.date).toLocaleDateString('fr-FR', { day: '2-digit', month: 'short' }), 
        value: p.indicateursSpecifiques['vma'] 
      }));
    
    if (vmaData.length > 0) {
      graphiques.evolutionVMA = {
        labels: vmaData.map(d => d.date),
        datasets: [{
          label: 'VMA (km/h)',
          data: vmaData.map(d => d.value),
          borderColor: '#10b981',
          backgroundColor: 'rgba(16,185,129,0.1)',
          fill: true,
          tension: 0.4
        }]
      };
    }

    // VO2max
    const vo2Data = periodPerformances
      .filter(p => p.indicateursSpecifiques?.['vo2max'] && p.indicateursSpecifiques['vo2max'] > 0)
      .map(p => ({ 
        date: new Date(p.date).toLocaleDateString('fr-FR', { day: '2-digit', month: 'short' }), 
        value: p.indicateursSpecifiques['vo2max'] 
      }));
    
    if (vo2Data.length > 0) {
      graphiques.evolutionVO2max = {
        labels: vo2Data.map(d => d.date),
        datasets: [{
          label: 'VO2max (ml/kg/min)',
          data: vo2Data.map(d => d.value),
          borderColor: '#8b5cf6',
          backgroundColor: 'rgba(139,92,246,0.1)',
          fill: true,
          tension: 0.4
        }]
      };
    }

    // Valeur Athlète
    const valeurData = periodMesures
      .filter(m => m.donneesSpecifiques?.valeur_athlete && m.donneesSpecifiques.valeur_athlete > 0)
      .map(m => ({ 
        date: new Date(m.dateMesure).toLocaleDateString('fr-FR', { day: '2-digit', month: 'short' }), 
        value: m.donneesSpecifiques.valeur_athlete 
      }));
    
    if (valeurData.length > 0) {
      graphiques.evolutionValeurAthlete = {
        labels: valeurData.map(d => d.date),
        datasets: [{
          label: 'Valeur Athlète (0-100)',
          data: valeurData.map(d => d.value),
          borderColor: '#f59e0b',
          backgroundColor: 'rgba(245,158,11,0.1)',
          fill: true,
          tension: 0.4
        }]
      };
    }

    // Distribution
    if (periodMesures.length > 0) {
      const typesMesures = periodMesures.reduce((acc, m) => {
        const type = m.typeMesure || 'Standard';
        acc[type] = (acc[type] || 0) + 1;
        return acc;
      }, {} as Record<string, number>);

      if (Object.keys(typesMesures).length > 0) {
        graphiques.distributionMesures = {
          labels: Object.keys(typesMesures),
          data: Object.values(typesMesures),
          colors: ['#3b82f6', '#10b981', '#f59e0b', '#ef4444', '#8b5cf6']
        };
      }
    }

    // ========== PLIS EVOLUTION (UNIQUEMENT AVEC VALEURS NON-NULLES) ==========
    // Filtrer les mesures qui ont des plis avec des valeurs non-nulles ET au moins 2 mesures
    const mesuresWithValidPlis = periodMesures.filter(m => {
      const plis = m.donneesSpecifiques?.plis;
      if (!plis) return false;
      return this.hasValidNonZeroValues(plis);
    });
    
    if (mesuresWithValidPlis.length >= 2) {
      const plisData = mesuresWithValidPlis.map(m => this.extractPlisData(m)).filter(d => d.values.some(v => v > 0));
      if (plisData.length >= 2) {
        graphiques.evolutionPlis = {
          labels: plisData.map(d => d.label),
          datasets: this.createPlisDatasets(plisData)
        };
      }
    }

    // ========== MENSURATIONS EVOLUTION (UNIQUEMENT AVEC VALEURS NON-NULLES) ==========
    // Filtrer les mesures qui ont des mensurations avec des valeurs non-nulles ET au moins 2 mesures
    const mesuresWithValidMensurations = periodMesures.filter(m => {
      const mensurations = m.donneesSpecifiques?.mensurations;
      if (!mensurations) return false;
      return this.hasValidNonZeroValues(mensurations);
    });
    
    if (mesuresWithValidMensurations.length >= 2) {
      const mensData = mesuresWithValidMensurations.map(m => this.extractMensurationsData(m)).filter(d => d.values.some(v => v > 0));
      if (mensData.length >= 2) {
        graphiques.evolutionMensurations = {
          labels: mensData.map(d => d.label),
          datasets: this.createMensurationsDatasets(mensData)
        };
      }
    }

    // ========== BASKETBALL CHARTS ==========
    const basketballMesures = periodMesures.filter(m => {
      const ds = m.donneesSpecifiques;
      if (!ds) return false;
      // Vérifier la présence de données Basketball
      return !!(ds.field_goals_percentage || ds.three_point_percentage || 
                ds.free_throw_percentage || ds.true_shooting_pct || ds.per ||
                ds.game_score || ds.steals_per_game || ds.blocks_per_game);
    }).sort((a, b) => new Date(b.dateMesure).getTime() - new Date(a.dateMesure).getTime());

    if (basketballMesures.length > 0) {
      const latestBBMeasure = basketballMesures[0];
      const ds = latestBBMeasure.donneesSpecifiques as Record<string, any>;
      const measureDate = new Date(latestBBMeasure.dateMesure).toLocaleDateString('fr-FR', { day: '2-digit', month: 'short' });

      // Shooting chart
      const shootingMetrics = [
        { key: 'field_goals_percentage', label: 'Field Goals %', color: '#3b82f6' },
        { key: 'three_point_percentage', label: '3 Points %', color: '#ef4444' },
        { key: 'free_throw_percentage', label: 'Lancers Francs %', color: '#10b981' },
        { key: 'true_shooting_pct', label: 'True Shooting %', color: '#f59e0b' }
      ].filter(m => ds[m.key] !== undefined && ds[m.key] !== null);

      if (shootingMetrics.length > 0) {
        graphiques.basketballShooting = {
          labels: shootingMetrics.map(m => m.label),
          datasets: [{
            label: `Shooting % - ${measureDate}`,
            data: shootingMetrics.map(m => ds[m.key]),
            backgroundColor: shootingMetrics.map(m => m.color),
            borderColor: shootingMetrics.map(m => m.color)
          }]
        };
      }

      // Advanced Metrics chart
      const advancedMetrics = [
        { key: 'per', label: 'PER', color: '#3b82f6' },
        { key: 'game_score', label: 'Game Score', color: '#ef4444' },
        { key: 'efficiency_rating', label: 'Efficiency', color: '#10b981' },
        { key: 'usage_rate', label: 'Usage Rate %', color: '#f59e0b' },
        { key: 'win_shares', label: 'Win Shares', color: '#8b5cf6' },
        { key: 'box_plus_minus', label: 'BPM', color: '#ec4899' },
        { key: 'value_over_replacement', label: 'VORP', color: '#06b6d4' }
      ].filter(m => ds[m.key] !== undefined && ds[m.key] !== null);

      if (advancedMetrics.length > 0) {
        graphiques.basketballAdvancedMetrics = {
          labels: advancedMetrics.map(m => m.label),
          datasets: [{
            label: `Métriques Avancées - ${measureDate}`,
            data: advancedMetrics.map(m => ds[m.key]),
            backgroundColor: advancedMetrics.map(m => m.color),
            borderColor: advancedMetrics.map(m => m.color)
          }]
        };
      }

      // Per-Game Stats chart
      const perGameMetrics = [
        { key: 'steals_per_game', label: 'Interceptions', color: '#3b82f6' },
        { key: 'blocks_per_game', label: 'Contres', color: '#ef4444' },
        { key: 'turnovers_per_game', label: 'Pertes de balle', color: '#10b981' },
        { key: 'fouls_per_game', label: 'Fautes', color: '#f59e0b' },
        { key: 'points_per_possession', label: 'Pts/Possession', color: '#8b5cf6' }
      ].filter(m => ds[m.key] !== undefined && ds[m.key] !== null);

      if (perGameMetrics.length > 0) {
        graphiques.basketballPerGameStats = {
          labels: perGameMetrics.map(m => m.label),
          datasets: [{
            label: `Stats par Match - ${measureDate}`,
            data: perGameMetrics.map(m => ds[m.key]),
            backgroundColor: 'rgba(59, 130, 246, 0.2)',
            borderColor: '#3b82f6'
          }]
        };
      }
    }

    console.log('Graphiques générés avec période:', dateDebut, '-', dateFin);
    return graphiques;
  }

  // Helper methods for swimming/football charts with non-zero validation
  private extractPlisData(m: any): { label: string, values: number[] } {
    let plisValues: number[] = [];
    const data = m.donneesSpecifiques.plis;
    
    if (Array.isArray(data)) {
      plisValues = data.map(v => typeof v === 'number' ? v : parseFloat(v)).filter(v => !isNaN(v));
    } else if (typeof data === 'string') {
      try {
        const parsed = JSON.parse(data);
        if (Array.isArray(parsed)) {
          plisValues = parsed.map(v => typeof v === 'number' ? v : parseFloat(v)).filter(v => !isNaN(v));
        }
      } catch {
        plisValues = data.split(',').map(v => parseFloat(v.trim())).filter(v => !isNaN(v));
      }
    }
    
    return {
      label: new Date(m.dateMesure).toLocaleDateString('fr-FR', { day: '2-digit', month: 'short' }),
      values: plisValues.slice(0, 4) // Max 4 plis
    };
  }

  private extractMensurationsData(m: any): { label: string, values: number[] } {
    let mensValues: number[] = [];
    const data = m.donneesSpecifiques.mensurations;
    
    if (Array.isArray(data)) {
      mensValues = data.map(v => typeof v === 'number' ? v : parseFloat(v)).filter(v => !isNaN(v));
    } else if (typeof data === 'string') {
      try {
        const parsed = JSON.parse(data);
        if (Array.isArray(parsed)) {
          mensValues = parsed.map(v => typeof v === 'number' ? v : parseFloat(v)).filter(v => !isNaN(v));
        }
      } catch {
        mensValues = data.split(',').map(v => parseFloat(v.trim())).filter(v => !isNaN(v));
      }
    }
    
    return {
      label: new Date(m.dateMesure).toLocaleDateString('fr-FR', { day: '2-digit', month: 'short' }),
      values: mensValues.slice(0, 6) // Max 6 mensurations
    };
  }

  private createPlisDatasets(plisData: any[]): any[] {
    const plisNames = ['Sous-scapulaire', 'Abdominal', 'Cuisse', 'Supra-iliaque'];
    const colors = ['#3b82f6', '#ef4444', '#10b981', '#f59e0b'];
    const datasets: any[] = [];
    
    for (let i = 0; i < plisNames.length; i++) {
      const data = plisData.map(d => d.values[i] || 0);
      // Only add dataset if there is at least one non-zero value
      if (data.some(v => v > 0)) {
        datasets.push({
          label: plisNames[i],
          data: data,
          borderColor: colors[i],
          backgroundColor: 'transparent',
          fill: false,
          tension: 0.4,
          pointBackgroundColor: colors[i],
          pointBorderColor: '#ffffff',
          pointBorderWidth: 2,
          pointRadius: 4,
          pointHoverRadius: 6
        });
      }
    }
    
    return datasets;
  }

  private createMensurationsDatasets(mensData: any[]): any[] {
    const mensNames = ['Bras', 'Avant-bras', 'Poitrine', 'Taille', 'Hanche', 'Cuisse'];
    const colors = ['#3b82f6', '#ef4444', '#10b981', '#f59e0b', '#8b5cf6', '#ec4899'];
    const datasets: any[] = [];
    
    for (let i = 0; i < mensNames.length; i++) {
      const data = mensData.map(d => d.values[i] || 0);
      // Only add dataset if there is at least one non-zero value
      if (data.some(v => v > 0)) {
        datasets.push({
          label: mensNames[i],
          data: data,
          borderColor: colors[i],
          backgroundColor: 'transparent',
          fill: false,
          tension: 0.4,
          pointBackgroundColor: colors[i],
          pointBorderColor: '#ffffff',
          pointBorderWidth: 2,
          pointRadius: 4,
          pointHoverRadius: 6
        });
      }
    }
    
    return datasets;
  }

  // Calculer les statistiques avec une période spécifique
  private calculerStatistiquesGlobalesAvecPeriode(dateDebut: Date, dateFin: Date): any {
    const periodMesures = this.allMesures.filter(m => {
      const mesureDate = new Date(m.dateMesure);
      return mesureDate >= new Date(dateDebut) && mesureDate <= new Date(dateFin);
    });

    const periodPerformances = this.allPerformances.filter(p => {
      const perfDate = new Date(p.date);
      return perfDate >= new Date(dateDebut) && perfDate <= new Date(dateFin);
    });

    if (periodMesures.length === 0 && periodPerformances.length === 0) {
      return null;
    }

    const poidsValues = periodMesures.filter(m => m.poids).map(m => m.poids);
    const imcValues = periodMesures.filter(m => m.imc).map(m => m.imc);
    const mgValues = periodMesures.filter(m => m.pourcentageMG).map(m => m.pourcentageMG);
    const vmaValues = periodPerformances.filter(p => p.indicateursSpecifiques?.vma).map(p => p.indicateursSpecifiques.vma);
    const vo2Values = periodPerformances.filter(p => p.indicateursSpecifiques?.vo2max).map(p => p.indicateursSpecifiques.vo2max);
    const valeurAthleteValues = periodMesures.filter(m => m.donneesSpecifiques?.valeur_athlete).map(m => m.donneesSpecifiques.valeur_athlete);
    const blessureValues = periodMesures.filter(m => m.donneesSpecifiques?.pourcentage_blessure).map(m => m.donneesSpecifiques.pourcentage_blessure);

    const moyenne = (arr: number[]) => arr.length > 0 ? arr.reduce((a, b) => a + b, 0) / arr.length : 0;

    let progressionPoids = 0, progressionIMC = 0, progressionMG = 0, progressionVMA = 0;
    
    if (periodMesures.length >= 2) {
      const premiere = periodMesures[0];
      const derniere = periodMesures[periodMesures.length - 1];
      if (premiere.poids && derniere.poids) progressionPoids = ((derniere.poids - premiere.poids) / premiere.poids) * 100;
      if (premiere.imc && derniere.imc) progressionIMC = ((derniere.imc - premiere.imc) / premiere.imc) * 100;
      if (premiere.pourcentageMG && derniere.pourcentageMG) progressionMG = ((derniere.pourcentageMG - premiere.pourcentageMG) / premiere.pourcentageMG) * 100;
    }
    
    if (periodPerformances.length >= 2) {
      const premiere = periodPerformances[0];
      const derniere = periodPerformances[periodPerformances.length - 1];
      if (premiere.indicateursSpecifiques?.vma && derniere.indicateursSpecifiques?.vma) {
        progressionVMA = ((derniere.indicateursSpecifiques.vma - premiere.indicateursSpecifiques.vma) / premiere.indicateursSpecifiques.vma) * 100;
      }
    }

    return {
      nombreMesures: periodMesures.length,
      nombrePerformances: periodPerformances.length,
      nombreConseils: this.dashboardData.conseils?.length || 0,
      moyennePoids: Math.round(moyenne(poidsValues) * 10) / 10,
      moyenneIMC: Math.round(moyenne(imcValues) * 10) / 10,
      moyenneMG: Math.round(moyenne(mgValues) * 10) / 10,
      moyenneVMA: Math.round(moyenne(vmaValues) * 10) / 10,
      moyenneVO2max: Math.round(moyenne(vo2Values) * 10) / 10,
      moyenneValeurAthlete: Math.round(moyenne(valeurAthleteValues) * 10) / 10,
      moyenneBlessure: Math.round(moyenne(blessureValues) * 10) / 10,
      progressionPoids: Math.round(progressionPoids * 10) / 10,
      progressionIMC: Math.round(progressionIMC * 10) / 10,
      progressionMG: Math.round(progressionMG * 10) / 10,
      progressionVMA: Math.round(progressionVMA * 10) / 10
    };
  }

  // ========== AFFICHAGE D'UN RAPPORT EXISTANT ==========

  voirRapport(rapport: Rapport): void {
    console.log('Viewing rapport:', rapport);
    this.rapportSelectionne = rapport;
    
    // Pour un rapport existant, les graphiques et stats sont déjà dans le rapport
    // Mais on peut les régénérer si besoin
    if (!rapport.graphiques || Object.keys(rapport.graphiques).length === 0) {
      this.rapportSelectionne.graphiques = this.genererGraphiquesPourRapportAvecPeriode(
        rapport.dateDebut, 
        rapport.dateFin
      );
    }
    if (!rapport.statistiquesGlobales) {
      this.rapportSelectionne.statistiquesGlobales = this.calculerStatistiquesGlobalesAvecPeriode(
        rapport.dateDebut, 
        rapport.dateFin
      );
    }
    
    this.cdr.detectChanges();
    this.scheduleChartRender();
  }

  // Rafraîchir les graphiques du rapport actuellement affiché
  refreshChartDisplay(): void {
    console.log('Refreshing charts...');
    if (this.rapportSelectionne) {
      this.rapportSelectionne.graphiques = this.genererGraphiquesPourRapportAvecPeriode(
        this.rapportSelectionne.dateDebut,
        this.rapportSelectionne.dateFin
      );
      this.rapportSelectionne.statistiquesGlobales = this.calculerStatistiquesGlobalesAvecPeriode(
        this.rapportSelectionne.dateDebut,
        this.rapportSelectionne.dateFin
      );
      this.scheduleChartRender();
    }
  }

  private scheduleChartRender(): void {
    if (this.renderTimeout) {
      clearTimeout(this.renderTimeout);
    }
    
    this.renderTimeout = setTimeout(() => {
      this.initDetailCharts();
    }, 500);
  }

  private initDetailCharts(): void {
    if (!this.rapportSelectionne || !this.rapportSelectionne.graphiques) {
      console.log('No graphiques available');
      return;
    }
    
    console.log('Initializing charts with graphiques:', Object.keys(this.rapportSelectionne.graphiques));
    
    this.renderTimeout = setTimeout(() => {
      this.renderAllCharts();
    }, 200);
  }

  private renderAllCharts(): void {
    if (!this.rapportSelectionne || !this.rapportSelectionne.graphiques) {
      return;
    }
    
    this.destroyCharts();
    
    const graphiques = this.rapportSelectionne.graphiques;
    
    if (graphiques.evolutionIMC && graphiques.evolutionIMC.labels && graphiques.evolutionIMC.labels.length > 0) {
      this.createLineChart('imcDetailChart', graphiques.evolutionIMC);
    }
    
    if (graphiques.evolutionMG && graphiques.evolutionMG.labels && graphiques.evolutionMG.labels.length > 0) {
      this.createLineChart('mgDetailChart', graphiques.evolutionMG);
    }
    
    if (graphiques.evolutionBlessure && graphiques.evolutionBlessure.labels && graphiques.evolutionBlessure.labels.length > 0) {
      this.createLineChart('blessureDetailChart', graphiques.evolutionBlessure);
    }
    
    if (graphiques.evolutionVMA && graphiques.evolutionVMA.labels && graphiques.evolutionVMA.labels.length > 0) {
      this.createLineChart('vmaDetailChart', graphiques.evolutionVMA);
    }
    
    if (graphiques.evolutionVO2max && graphiques.evolutionVO2max.labels && graphiques.evolutionVO2max.labels.length > 0) {
      this.createLineChart('vo2maxDetailChart', graphiques.evolutionVO2max);
    }
    
    if (graphiques.evolutionValeurAthlete && graphiques.evolutionValeurAthlete.labels && graphiques.evolutionValeurAthlete.labels.length > 0) {
      this.createLineChart('valeurAthleteDetailChart', graphiques.evolutionValeurAthlete);
    }
    
    if (graphiques.distributionMesures && graphiques.distributionMesures.labels && graphiques.distributionMesures.labels.length > 0) {
      this.createPieChart('distributionDetailChart', graphiques.distributionMesures);
    }
    
    // Swimming/Football charts - only if they have valid data
    if (graphiques.evolutionPlis && graphiques.evolutionPlis.labels && graphiques.evolutionPlis.labels.length > 0) {
      // Check if the datasets have any non-zero values
      const hasValidData = graphiques.evolutionPlis.datasets?.some((ds: any) => 
        ds.data && ds.data.some((v: number) => v > 0)
      );
      if (hasValidData) {
        this.createLineChart('plisDetailChart', graphiques.evolutionPlis);
      }
    }
    
    if (graphiques.evolutionMensurations && graphiques.evolutionMensurations.labels && graphiques.evolutionMensurations.labels.length > 0) {
      const hasValidData = graphiques.evolutionMensurations.datasets?.some((ds: any) => 
        ds.data && ds.data.some((v: number) => v > 0)
      );
      if (hasValidData) {
        this.createLineChart('mensurationsDetailChart', graphiques.evolutionMensurations);
      }
    }

    // Basketball charts
    if (graphiques.basketballShooting && graphiques.basketballShooting.labels && graphiques.basketballShooting.labels.length > 0) {
      this.createBarChart('basketballShootingDetailChart', graphiques.basketballShooting, 0, 100);
    }
    
    if (graphiques.basketballAdvancedMetrics && graphiques.basketballAdvancedMetrics.labels && graphiques.basketballAdvancedMetrics.labels.length > 0) {
      this.createBarChart('basketballAdvancedMetricsDetailChart', graphiques.basketballAdvancedMetrics);
    }
    
    if (graphiques.basketballPerGameStats && graphiques.basketballPerGameStats.labels && graphiques.basketballPerGameStats.labels.length > 0) {
      this.createBarChart('basketballPerGameStatsDetailChart', graphiques.basketballPerGameStats);
    }
  }

  private createLineChart(canvasId: string, data: GraphData): void {
    const canvas = document.getElementById(canvasId) as HTMLCanvasElement;
    
    if (!canvas) {
      console.warn(`Canvas ${canvasId} not found, retrying in 300ms`);
      setTimeout(() => {
        this.createLineChart(canvasId, data);
      }, 300);
      return;
    }
    
    const ctx = canvas.getContext('2d');
    if (!ctx) {
      console.error(`Context for ${canvasId} not found`);
      return;
    }
    
    if (!data || !data.labels || !data.datasets || data.labels.length === 0) {
      console.warn(`Invalid data for ${canvasId}`);
      return;
    }
    
    console.log(`Creating chart for ${canvasId} with ${data.labels.length} labels`);
    
    const chart = new Chart(ctx, {
      type: 'line',
      data: {
        labels: data.labels,
        datasets: data.datasets.map((ds: any) => ({
          ...ds,
          tension: 0.4,
          pointRadius: 4,
          pointHoverRadius: 6,
          fill: true
        }))
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: {
          legend: { position: 'top' as const },
          tooltip: { mode: 'index', intersect: false }
        },
        scales: {
          y: { 
            beginAtZero: false, 
            grid: { color: 'rgba(0, 0, 0, 0.05)' } 
          }
        }
      }
    });
    
    if (canvasId === 'imcDetailChart') this.imcChart = chart;
    else if (canvasId === 'mgDetailChart') this.mgChart = chart;
    else if (canvasId === 'blessureDetailChart') this.blessureChart = chart;
    else if (canvasId === 'vmaDetailChart') this.vmaChart = chart;
    else if (canvasId === 'vo2maxDetailChart') this.vo2maxChart = chart;
    else if (canvasId === 'valeurAthleteDetailChart') this.valeurAthleteChart = chart;
    else if (canvasId === 'plisDetailChart') this.plisChart = chart;
    else if (canvasId === 'mensurationsDetailChart') this.mensurationsChart = chart;
    
    console.log(`Chart created successfully for ${canvasId}`);
  }

  private createBarChart(canvasId: string, data: any, min?: number, max?: number): void {
    const canvas = document.getElementById(canvasId) as HTMLCanvasElement;
    if (!canvas) {
      setTimeout(() => this.createBarChart(canvasId, data, min, max), 300);
      return;
    }
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    const chart = new Chart(ctx, {
      type: 'bar',
      data: {
        labels: data.labels,
        datasets: data.datasets
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        scales: {
          y: { beginAtZero: true, min: min, max: max }
        }
      }
    });
    if (canvasId === 'basketballShootingDetailChart') this.basketballShootingChart = chart;
    else if (canvasId === 'basketballAdvancedMetricsDetailChart') this.basketballAdvancedMetricsChart = chart;
    else if (canvasId === 'basketballPerGameStatsDetailChart') this.basketballPerGameStatsChart = chart;
  }

  private createPieChart(canvasId: string, data: any): void {
    const canvas = document.getElementById(canvasId) as HTMLCanvasElement;
    
    if (!canvas) {
      setTimeout(() => {
        this.createPieChart(canvasId, data);
      }, 300);
      return;
    }
    
    const ctx = canvas.getContext('2d');
    if (!ctx) return;
    
    this.distributionChart = new Chart(ctx, {
      type: 'doughnut',
      data: {
        labels: data.labels,
        datasets: [{
          data: data.data,
          backgroundColor: data.colors || ['#3b82f6', '#10b981', '#f59e0b', '#ef4444', '#8b5cf6'],
          borderWidth: 0
        }]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: { legend: { position: 'bottom' as const } },
        cutout: '60%'
      }
    });
  }

  private destroyCharts(): void {
    if (this.imcChart) { this.imcChart.destroy(); this.imcChart = null; }
    if (this.mgChart) { this.mgChart.destroy(); this.mgChart = null; }
    if (this.blessureChart) { this.blessureChart.destroy(); this.blessureChart = null; }
    if (this.vmaChart) { this.vmaChart.destroy(); this.vmaChart = null; }
    if (this.vo2maxChart) { this.vo2maxChart.destroy(); this.vo2maxChart = null; }
    if (this.valeurAthleteChart) { this.valeurAthleteChart.destroy(); this.valeurAthleteChart = null; }
    if (this.distributionChart) { this.distributionChart.destroy(); this.distributionChart = null; }
    if (this.plisChart) { this.plisChart.destroy(); this.plisChart = null; }
    if (this.mensurationsChart) { this.mensurationsChart.destroy(); this.mensurationsChart = null; }
    if (this.basketballShootingChart) { this.basketballShootingChart.destroy(); this.basketballShootingChart = null; }
    if (this.basketballAdvancedMetricsChart) { this.basketballAdvancedMetricsChart.destroy(); this.basketballAdvancedMetricsChart = null; }
    if (this.basketballPerGameStatsChart) { this.basketballPerGameStatsChart.destroy(); this.basketballPerGameStatsChart = null; }
  }

  // ========== TÉLÉCHARGEMENT ET SUPPRESSION ==========

  telechargerRapport(rapport: Rapport): void {
    if (!rapport.idRapport) return;
    
    if (rapport.typeRapport === 'PDF') {
      const sub = this.rapportService.telechargerRapportPDF(rapport.idRapport).subscribe({
        next: (blob) => {
          const url = window.URL.createObjectURL(blob);
          const a = document.createElement('a');
          a.href = url;
          a.download = `rapport_${rapport.titre.replace(/\s+/g, '_')}.pdf`;
          a.click();
          window.URL.revokeObjectURL(url);
          this.successMessage = 'Téléchargement démarré';
          setTimeout(() => this.successMessage = '', 2000);
        },
        error: (err) => {
          console.error('Error downloading PDF:', err);
          this.errorMessage = 'Erreur lors du téléchargement';
        }
      });
      this.subscriptions.push(sub);
    } else if (rapport.typeRapport === 'WORD') {
      const sub = this.rapportService.telechargerRapportWord(rapport.idRapport).subscribe({
        next: (blob) => {
          const url = window.URL.createObjectURL(blob);
          const a = document.createElement('a');
          a.href = url;
          a.download = `rapport_${rapport.titre.replace(/\s+/g, '_')}.docx`;
          a.click();
          window.URL.revokeObjectURL(url);
          this.successMessage = 'Téléchargement démarré';
          setTimeout(() => this.successMessage = '', 2000);
        },
        error: (err) => {
          console.error('Error downloading Word:', err);
          this.errorMessage = 'Erreur lors du téléchargement';
        }
      });
      this.subscriptions.push(sub);
    }
  }

  openDeleteConfirm(rapport: Rapport, event: Event): void {
    event.stopPropagation();
    this.rapportToDelete = rapport;
    this.showDeleteConfirm = true;
    this.cdr.detectChanges();
  }

  cancelDelete(): void {
    this.showDeleteConfirm = false;
    this.rapportToDelete = null;
    this.deleting = false;
    this.cdr.detectChanges();
  }

  confirmDelete(): void {
    if (!this.rapportToDelete || !this.rapportToDelete.idRapport) {
      this.cancelDelete();
      return;
    }
    
    this.deleting = true;
    const id = this.rapportToDelete.idRapport;
    
    const sub = this.rapportService.deleteRapport(id).subscribe({
      next: () => {
        this.allRapports = this.allRapports.filter(r => r.idRapport !== id);
        this.applyRapportFilter(); // Re-filtrer après suppression
        if (this.rapportSelectionne?.idRapport === id) {
          this.rapportSelectionne = null;
          this.destroyCharts();
        }
        this.successMessage = 'Rapport supprimé avec succès';
        setTimeout(() => this.successMessage = '', 3000);
        
        this.cancelDelete();
        this.cdr.detectChanges();
      },
      error: (err) => {
        console.error('Error deleting rapport:', err);
        this.errorMessage = 'Erreur lors de la suppression du rapport';
        setTimeout(() => this.errorMessage = '', 3000);
        this.deleting = false;
        this.showDeleteConfirm = false;
        this.cdr.detectChanges();
      }
    });
    this.subscriptions.push(sub);
  }

  fermerDetails(): void {
    this.rapportSelectionne = null;
    this.destroyCharts();
    this.cdr.detectChanges();
  }

  refreshData(): void {
    this.loadDashboardData();
    this.loadAllRapports();
  }

  // ========== UTILITAIRES ==========

  getProgressionSign(value: number): string {
    return value > 0 ? '+' : '';
  }

  getRiskColor(risk: number): string {
    if (risk < 30) return 'linear-gradient(90deg, #10b981, #059669)';
    if (risk < 60) return 'linear-gradient(90deg, #f59e0b, #d97706)';
    return 'linear-gradient(90deg, #ef4444, #dc2626)';
  }

  formaterDate(date: any): string {
    if (!date) return '';
    const d = new Date(date);
    return d.toLocaleDateString('fr-FR', {
      day: '2-digit',
      month: '2-digit',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit'
    });
  }

  formatShortDate(date: any): string {
    if (!date) return '';
    try {
      const d = new Date(date);
      if (!isNaN(d.getTime())) {
        return d.toLocaleDateString('fr-FR', { day: '2-digit', month: '2-digit', year: 'numeric' });
      }
    } catch (e) {
      // Si ce n'est pas une date valide, retourner la chaîne originale
    }
    // Si c'est déjà une chaîne formatée, la retourner telle quelle
    if (typeof date === 'string') {
      return date;
    }
    return '';
  }

  formatDateDisplay(date: any): string {
    if (!date) return '';
    const d = new Date(date);
    return d.toLocaleDateString('fr-FR', { day: '2-digit', month: '2-digit', year: 'numeric' });
  }

  getTypeIcon(type: string): string {
    return type === 'PDF' ? 'bi-file-pdf text-danger' : 'bi-file-word text-primary';
  }

  private formatDate(date: Date): string {
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const day = String(date.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
  }

  // Accesseurs pour le template
  get rapports(): Rapport[] {
    return this.filteredRapports;
  }
}