// athlete-dashboard.component.ts
import { Component, OnInit, OnDestroy, AfterViewChecked } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { DashboardService, AthleteDashboardData } from '../../services/dashboard.service';
import { UserService } from '../../services/user.service';
import { Dashboard, MesureTemporelle, Performance, Conseil } from '../../models/athlete-dashboard.model';
import { Chart, registerables, ChartConfiguration } from 'chart.js';

Chart.register(...registerables);

type PeriodPreset = '2weeks' | '1month' | '3months' | '6months' | '1year' | 'all';

@Component({
  selector: 'app-athlete-dashboard',
  templateUrl: './athlete-dashboard.component.html',
  styleUrls: ['./athlete-dashboard.component.css']
})
export class AthleteDashboardComponent implements OnInit, OnDestroy, AfterViewChecked {
  athleteId: string = '';
  athleteName: string = '';
  athleteSpecialty: string = '';
  isLoading: boolean = true;
  error: string | null = null;

  dashboardData: AthleteDashboardData | null = null;
  dashboard: Dashboard | null = null;
  mesures: MesureTemporelle[] = [];
  performances: Performance[] = [];
  conseils: Conseil[] = [];
  latestMeasure: MesureTemporelle | null = null;
  latestPerformance: Performance | null = null;

  // Filtered data for charts and conseils
  filteredMesures: MesureTemporelle[] = [];
  filteredPerformances: Performance[] = [];
  filteredConseils: Conseil[] = [];
  
  // Period filter
  selectedPreset: PeriodPreset = 'all';
  customStartDate: string = '';
  customEndDate: string = '';
  isCustomRangeActive: boolean = false;
  
  // Conseils filter (can be independent from charts filter)
  conseilsStartDate: string = '';
  conseilsEndDate: string = '';
  conseilsFilterActive: boolean = false;
  conseilsFilterPreset: PeriodPreset = 'all';
  
  periodOptions: { value: PeriodPreset; label: string }[] = [
    { value: '2weeks', label: '2 semaines' },
    { value: '1month', label: '1 mois' },
    { value: '3months', label: '3 mois' },
    { value: '6months', label: '6 mois' },
    { value: '1year', label: '1 an' },
    { value: 'all', label: 'Tout' }
  ];

  stats = {
    totalMesures: 0,
    totalPerformances: 0,
    totalConseils: 0,
    avgIMC: 0,
    avgMG: 0,
    latestVMA: 0,
    latestVO2max: 0,
    evolutionVMA: 0,
    evolutionVO2max: 0,
    avgValeurAthlete: 0,
    latestValeurAthlete: 0,
    avgBlessure: 0,
    latestBlessure: 0
  };

  // Chart data availability flags
  hasValeurAthleteData: boolean = false;
  hasBlessureData: boolean = false;
  hasVMAData: boolean = false;
  hasVO2MaxData: boolean = false;
  hasImcData: boolean = false;
  hasMgData: boolean = false;
  
  // Flags pour les plis et mensurations
  hasPlisData: boolean = false;
  hasMensurationsData: boolean = false;
  hasNonZeroPlisData: boolean = false;
  hasNonZeroMensurationsData: boolean = false;
  isSwimmingAthlete: boolean = false;
  isFootballAthlete: boolean = false;
  
  // Nouveaux flags pour le basketball
  isBasketballAthlete: boolean = false;
  hasBasketballAdvancedData: boolean = false;
  hasShootingData: boolean = false;
  hasAdvancedMetricsData: boolean = false;
  hasPerGameStatsData: boolean = false;
  
  // Basketball selected measure for fixed date display
  basketballSelectedMeasureId: string = '';
  basketballSelectedMeasure: MesureTemporelle | null = null;
  basketballMeasuresList: MesureTemporelle[] = [];

  // Medical charts
  private imcChart: Chart | null = null;
  private mgChart: Chart | null = null;
  private blessureChart: Chart | null = null;
  
  // Sports charts
  private vmaChart: Chart | null = null;
  private vo2maxChart: Chart | null = null;
  private valeurAthleteChart: Chart | null = null;
  
  // Graphiques pour les plis et mensurations
  private plisEvolutionChart: Chart | null = null;
  private mensurationsEvolutionChart: Chart | null = null;
  
  // Graphiques pour le basketball
  private basketballShootingChart: Chart | null = null;
  private basketballAdvancedMetricsChart: Chart | null = null;
  private basketballPerGameStatsChart: Chart | null = null;

  // Chart section visibility
  showMedicalCharts: boolean = true;
  showSportsCharts: boolean = true;
  showPlisMensurationsCharts: boolean = true;
  showBasketballCharts: boolean = true;

  displayMode: 'dashboard' | 'mesures' | 'performances' | 'conseils' = 'dashboard';
  private previousDisplayMode: 'dashboard' | 'mesures' | 'performances' | 'conseils' = 'dashboard';

  sportConfig: any = {
    football: {
      name: 'Football',
      metrics: ['VMA', 'VO2max', 'Distance Yo-Yo'],
      positions: ['Gardien de but', 'Défenseur', 'Milieu', 'Attaquant']
    },
    basketball: {
      name: 'Basketball',
      metrics: ['Points', 'Rebonds', 'Passes', 'PER', 'True Shooting %', 'Efficiency'],
      positions: ['Meneur', 'Arrière', 'Ailier', 'Ailier fort', 'Pivot']
    },
    natation: {
      name: 'Natation',
      metrics: ['Temps 100m', 'VO2max', 'Volume/semaine', 'Plis', 'Mensurations'],
      positions: ['Crawl', 'Brasse', 'Papillon', 'Dos']
    }
  };

  currentSportConfig: any = null;

  private indicatorLabels: Record<string, string> = {
    'vma': 'VMA', 'vo2max': 'VO₂max', 'distance_yo_yo': 'Distance Yo-Yo',
    'points_par_match': 'Points par match', 'per': 'PER',
    'rebonds_par_match': 'Rebonds par match', 'passes_par_match': 'Passes par match',
    'interceptions_par_match': 'Interceptions par match', 'contres_par_match': 'Contres par match',
    'temps_100m': 'Temps 100m', 'volume_km_semaine': 'Volume km/semaine',
    'nage': 'Nage', 'meilleur_temps_100m': 'Meilleur temps 100m', 'meilleur_temps_200m': 'Meilleur temps 200m'
  };

  private indicatorUnits: Record<string, string> = {
    'vma': 'km/h', 'vo2max': 'ml/kg/min', 'distance_yo_yo': 'm',
    'points_par_match': 'pts', 'per': '', 'rebonds_par_match': 'reb',
    'passes_par_match': 'pass', 'interceptions_par_match': 'int', 'contres_par_match': 'ctr',
    'temps_100m': 's', 'volume_km_semaine': 'km', 'nage': '',
    'meilleur_temps_100m': 's', 'meilleur_temps_200m': 's'
  };

  // Noms des plis pour les graphiques
  private plisNames = ['Sous-scapulaire', 'Abdominal', 'Cuisse', 'Supra-iliaque'];
  // Noms des mensurations
  private mensurationsNames = ['Bras', 'Avant-bras', 'Poitrine', 'Taille', 'Hanche', 'Cuisse'];

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private dashboardService: DashboardService,
    private userService: UserService
  ) {}

  ngOnInit(): void {
    this.route.parent?.paramMap.subscribe(params => {
      const idFromParams = params.get('id') || params.get('athleteId');

      if (idFromParams && idFromParams !== 'undefined') {
        this.athleteId = idFromParams;
        console.log('Athlete ID set from parent route:', this.athleteId);
        this.loadAthleteDashboard();
      } else {
        this.route.paramMap.subscribe(ownParams => {
          const ownId = ownParams.get('id') || ownParams.get('athleteId');
          if (ownId && ownId !== 'undefined') {
            this.athleteId = ownId;
            console.log('Athlete ID set from own route:', this.athleteId);
            this.loadAthleteDashboard();
          } else {
            console.error('No valid athlete ID found in any route params');
            this.error = 'ID athlète non trouvé dans l\'URL';
            this.isLoading = false;
          }
        });
      }
    });
  }

  ngAfterViewChecked(): void {
    if (this.displayMode === 'dashboard' && this.previousDisplayMode !== 'dashboard') {
      console.log('Returning to dashboard, re-rendering charts...');
      setTimeout(() => this.renderCharts(), 50);
    }
    this.previousDisplayMode = this.displayMode;
  }

  ngOnDestroy(): void {
    this.destroyCharts();
  }

  loadAthleteDashboard(): void {
    if (!this.athleteId || this.athleteId === 'undefined') {
      this.error = 'ID athlète invalide.';
      this.isLoading = false;
      return;
    }

    this.isLoading = true;
    this.error = null;

    console.log('Loading dashboard for athlete ID:', this.athleteId);

    this.userService.getAthleteProfile(this.athleteId).subscribe({
      next: (athlete) => {
        console.log('Athlete profile received:', athlete);
        if (athlete) {
          this.athleteName = athlete.nomComplet || 'Athlète';
          this.athleteSpecialty = athlete.specialiteAthlete || '';
          this.setSportConfig(this.athleteSpecialty);
          this.isSwimmingAthlete = this.athleteSpecialty?.toLowerCase().includes('natation') || 
                                    this.athleteSpecialty?.toLowerCase().includes('nage');
          this.isFootballAthlete = this.athleteSpecialty?.toLowerCase().includes('foot') || 
                                    this.athleteSpecialty?.toLowerCase().includes('football');
          this.isBasketballAthlete = this.athleteSpecialty?.toLowerCase().includes('basket') || 
                                      this.athleteSpecialty?.toLowerCase().includes('basketball');
          this.loadCompleteDashboard(athlete);
        } else {
          this.loadCompleteDashboard(null);
        }
      },
      error: (err) => {
        console.error('Error loading athlete profile:', err);
        this.loadCompleteDashboard(null);
      }
    });
  }

  loadCompleteDashboard(athleteData: any): void {
    if (!this.athleteId || this.athleteId === 'undefined') {
      this.error = 'ID athlète invalide';
      this.isLoading = false;
      return;
    }

    console.log('Loading complete dashboard for athlete:', this.athleteId);

    this.dashboardService.getAthleteCompleteDashboard(this.athleteId, athleteData).subscribe({
      next: (data: AthleteDashboardData) => {
        console.log('Dashboard data received:', data);
        this.dashboardData = data;
        this.dashboard = data.dashboard;
        this.mesures = data.mesures || [];
        this.performances = data.performances || [];
        this.conseils = data.conseils || [];
        this.latestMeasure = data.derniereMesure || null;
        this.latestPerformance = data.dernierePerformance || null;

        if (!this.athleteName && this.dashboard?.nomAthlete) {
          this.athleteName = this.dashboard.nomAthlete;
        }

        // Initialize basketball measures list
        this.initBasketballMeasuresList();
        
        // Auto-select the latest measure for basketball charts if available
        if (this.isBasketballAthlete && this.basketballMeasuresList.length > 0) {
          this.basketballSelectedMeasureId = this.basketballMeasuresList[0].idMesure || '';
          this.basketballSelectedMeasure = this.basketballMeasuresList[0];
        }

        this.applyPeriodFilter();
        this.applyConseilsFilter();
        this.calculateStatistics();
        setTimeout(() => this.renderCharts(), 100);
        this.isLoading = false;
      },
      error: (err) => {
        console.error('Error loading dashboard:', err);
        this.error = 'Erreur lors du chargement: ' + (err.message || 'Erreur inconnue');
        this.isLoading = false;
      }
    });
  }

  // ===================== BASKETBALL MEASURE SELECTION =====================
  
  initBasketballMeasuresList(): void {
    if (!this.isBasketballAthlete) {
      this.basketballMeasuresList = [];
      return;
    }
    
    // Get all measures that have basketball data
    this.basketballMeasuresList = this.mesures.filter(m => {
      const ds = m.donneesSpecifiques;
      if (!ds) return false;
      // Check if it has at least some basketball data
      return !!(ds.field_goals_percentage || ds.three_point_percentage || 
                ds.free_throw_percentage || ds.true_shooting_pct || ds.per);
    }).sort((a, b) => new Date(b.dateMesure).getTime() - new Date(a.dateMesure).getTime());
    
    console.log('Basketball measures list:', this.basketballMeasuresList.length);
  }
  
  onBasketballMeasureChange(): void {
    if (!this.basketballSelectedMeasureId) {
      this.basketballSelectedMeasure = null;
      this.renderBasketballChartsForSelectedMeasure();
      return;
    }
    
    this.basketballSelectedMeasure = this.basketballMeasuresList.find(
      m => m.idMesure === this.basketballSelectedMeasureId
    ) || null;
    
    this.renderBasketballChartsForSelectedMeasure();
  }
  
  getBasketballMeasureLabel(measure: MesureTemporelle): string {
    if (!measure) return '';
    const date = this.formatDate(measure.dateMesure);
    const hasShooting = !!(measure.donneesSpecifiques?.field_goals_percentage || 
                          measure.donneesSpecifiques?.three_point_percentage);
    const indicator = hasShooting ? '📊' : '📏';
    return `${indicator} ${date}`;
  }

  // ===================== PERIOD FILTER METHODS =====================

  setPresetFilter(preset: PeriodPreset): void {
    this.selectedPreset = preset;
    this.isCustomRangeActive = false;
    this.customStartDate = '';
    this.customEndDate = '';
    this.applyPeriodFilter();
    this.calculateStatistics();
    setTimeout(() => this.renderCharts(), 50);
  }

  applyCustomDateRange(): void {
    if (this.customStartDate || this.customEndDate) {
      this.isCustomRangeActive = true;
      this.selectedPreset = 'all';
      this.applyPeriodFilter();
      this.calculateStatistics();
      setTimeout(() => this.renderCharts(), 50);
    }
  }

  clearCustomDateRange(): void {
    this.customStartDate = '';
    this.customEndDate = '';
    this.isCustomRangeActive = false;
    this.selectedPreset = 'all';
    this.applyPeriodFilter();
    this.calculateStatistics();
    setTimeout(() => this.renderCharts(), 50);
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

    // Filter performances
    this.filteredPerformances = this.performances.filter(p => {
      const perfDate = new Date(p.date);
      if (startDate && perfDate < startDate) return false;
      if (endDate && perfDate > endDate) return false;
      return true;
    }).sort((a, b) => new Date(a.date).getTime() - new Date(b.date).getTime());

    this.hasValeurAthleteData = this.filteredMesures.some(m => m.donneesSpecifiques?.valeur_athlete && m.donneesSpecifiques.valeur_athlete > 0);
    this.hasBlessureData = this.filteredMesures.some(m => m.donneesSpecifiques?.pourcentage_blessure && m.donneesSpecifiques.pourcentage_blessure > 0);
    this.hasVMAData = this.filteredPerformances.some(p => p.indicateursSpecifiques?.['vma'] && p.indicateursSpecifiques['vma'] > 0);
    this.hasVO2MaxData = this.filteredPerformances.some(p => p.indicateursSpecifiques?.['vo2max'] && p.indicateursSpecifiques['vo2max'] > 0);
    
    // Vérifier les données de plis (au moins 2 mesures AVEC des valeurs non-nulles pour l'évolution)
    const mesuresWithPlis = this.filteredMesures.filter(m => {
      const plis = m.donneesSpecifiques?.plis;
      if (!plis) return false;
      const parsed = this.parseArrayField(plis);
      const hasNonZeroValues = parsed.some(v => v > 0);
      return parsed.length > 0 && hasNonZeroValues;
    });
    this.hasPlisData = mesuresWithPlis.length >= 2;
    this.hasNonZeroPlisData = mesuresWithPlis.length >= 2;
    
    // Vérifier les données de mensurations (au moins 2 mesures AVEC des valeurs non-nulles pour l'évolution)
    const mesuresWithMensurations = this.filteredMesures.filter(m => {
      const mensurations = m.donneesSpecifiques?.mensurations;
      if (!mensurations) return false;
      const parsed = this.parseArrayField(mensurations);
      const hasNonZeroValues = parsed.some(v => v > 0);
      return parsed.length > 0 && hasNonZeroValues;
    });
    this.hasMensurationsData = mesuresWithMensurations.length >= 2;
    this.hasNonZeroMensurationsData = mesuresWithMensurations.length >= 2;
    
    console.log('Plis data available:', this.hasPlisData, 'Non-zero values:', this.hasNonZeroPlisData);
    console.log('Mensurations data available:', this.hasMensurationsData, 'Non-zero values:', this.hasNonZeroMensurationsData);
    
    // Update basketball measures list based on filtered data
    this.updateBasketballMeasuresListFromFiltered();
    
    this.checkMedicalDataAvailability();
  }
  
  updateBasketballMeasuresListFromFiltered(): void {
    if (!this.isBasketballAthlete) {
      this.basketballMeasuresList = [];
      return;
    }
    
    this.basketballMeasuresList = this.filteredMesures.filter(m => {
      const ds = m.donneesSpecifiques;
      if (!ds) return false;
      return !!(ds.field_goals_percentage || ds.three_point_percentage || 
                ds.free_throw_percentage || ds.true_shooting_pct || ds.per);
    }).sort((a, b) => new Date(b.dateMesure).getTime() - new Date(a.dateMesure).getTime());
    
    // Reset selected measure if current selection is no longer in filtered list
    if (this.basketballSelectedMeasureId && 
        !this.basketballMeasuresList.some(m => m.idMesure === this.basketballSelectedMeasureId)) {
      if (this.basketballMeasuresList.length > 0) {
        this.basketballSelectedMeasureId = this.basketballMeasuresList[0].idMesure || '';
        this.basketballSelectedMeasure = this.basketballMeasuresList[0];
      } else {
        this.basketballSelectedMeasureId = '';
        this.basketballSelectedMeasure = null;
      }
    }
    
    this.checkBasketballDataAvailability();
  }

  checkMedicalDataAvailability(): void {
    this.hasImcData = this.filteredMesures.some(m => m.imc && m.imc > 0);
    this.hasMgData = this.filteredMesures.some(m => m.pourcentageMG && m.pourcentageMG > 0);
  }
  
  checkBasketballDataAvailability(): void {
    if (!this.isBasketballAthlete) {
      this.hasBasketballAdvancedData = false;
      this.hasShootingData = false;
      this.hasAdvancedMetricsData = false;
      this.hasPerGameStatsData = false;
      return;
    }
    
    // Check if we have any basketball data in the filtered measures
    const hasAnyData = this.basketballMeasuresList.length > 0;
    
    if (hasAnyData && this.basketballSelectedMeasure && this.basketballSelectedMeasure.donneesSpecifiques) {
      const ds = this.basketballSelectedMeasure.donneesSpecifiques;
      
      // Données de shoot
      this.hasShootingData = !!(ds.field_goals_percentage || ds.three_point_percentage || ds.free_throw_percentage || ds.true_shooting_pct);
      
      // Métriques avancées
      this.hasAdvancedMetricsData = !!(ds.per || ds.game_score || ds.efficiency_rating || ds.usage_rate || ds.win_shares);
      
      // Stats par match
      this.hasPerGameStatsData = !!(ds.steals_per_game || ds.blocks_per_game || ds.turnovers_per_game || ds.fouls_per_game);
      
      // Données avancées globales
      this.hasBasketballAdvancedData = this.hasShootingData || this.hasAdvancedMetricsData || this.hasPerGameStatsData;
    } else {
      this.hasShootingData = false;
      this.hasAdvancedMetricsData = false;
      this.hasPerGameStatsData = false;
      this.hasBasketballAdvancedData = hasAnyData;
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

    // Filter conseils by date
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

  setSportConfig(specialty: string): void {
    const s = (specialty || '').toLowerCase();
    if (s.includes('foot') || s.includes('defense') || s.includes('attaquant')) {
      this.currentSportConfig = this.sportConfig.football;
    } else if (s.includes('basket') || s.includes('pivot') || s.includes('meneur')) {
      this.currentSportConfig = this.sportConfig.basketball;
    } else if (s.includes('natation') || s.includes('nage')) {
      this.currentSportConfig = this.sportConfig.natation;
    } else {
      this.currentSportConfig = this.sportConfig.football;
    }
  }

  calculateStatistics(): void {
    this.stats.totalMesures = this.mesures.length;
    this.stats.totalPerformances = this.performances.length;
    this.stats.totalConseils = this.filteredConseils.length;

    const validIMC = this.filteredMesures.filter(m => m.imc && m.imc > 0);
    this.stats.avgIMC = validIMC.length > 0
      ? validIMC.reduce((s, m) => s + (m.imc || 0), 0) / validIMC.length : 0;

    const validMG = this.filteredMesures.filter(m => m.pourcentageMG && m.pourcentageMG > 0);
    this.stats.avgMG = validMG.length > 0
      ? validMG.reduce((s, m) => s + (m.pourcentageMG || 0), 0) / validMG.length : 0;

    const validValeurAthlete = this.filteredMesures.filter(m => m.donneesSpecifiques?.valeur_athlete && m.donneesSpecifiques.valeur_athlete > 0);
    this.stats.avgValeurAthlete = validValeurAthlete.length > 0
      ? validValeurAthlete.reduce((s, m) => s + (m.donneesSpecifiques!.valeur_athlete || 0), 0) / validValeurAthlete.length : 0;
    
    if (validValeurAthlete.length > 0) {
      this.stats.latestValeurAthlete = validValeurAthlete[validValeurAthlete.length - 1]?.donneesSpecifiques?.valeur_athlete || 0;
    }

    const validBlessure = this.filteredMesures.filter(m => m.donneesSpecifiques?.pourcentage_blessure && m.donneesSpecifiques.pourcentage_blessure > 0);
    this.stats.avgBlessure = validBlessure.length > 0
      ? validBlessure.reduce((s, m) => s + (m.donneesSpecifiques!.pourcentage_blessure || 0), 0) / validBlessure.length : 0;

    if (validBlessure.length > 0) {
      this.stats.latestBlessure = validBlessure[validBlessure.length - 1]?.donneesSpecifiques?.pourcentage_blessure || 0;
    }

    if (this.filteredPerformances.length > 0) {
      const latest = this.filteredPerformances[this.filteredPerformances.length - 1];
      this.stats.latestVMA = latest.indicateursSpecifiques?.['vma'] || 0;
      this.stats.latestVO2max = latest.indicateursSpecifiques?.['vo2max'] || 0;

      if (this.filteredPerformances.length >= 2) {
        const oldest = this.filteredPerformances[0];
        const oldVMA = oldest.indicateursSpecifiques?.['vma'] || 0;
        const oldVO2max = oldest.indicateursSpecifiques?.['vo2max'] || 0;
        if (oldVMA > 0) this.stats.evolutionVMA = ((this.stats.latestVMA - oldVMA) / oldVMA) * 100;
        if (oldVO2max > 0) this.stats.evolutionVO2max = ((this.stats.latestVO2max - oldVO2max) / oldVO2max) * 100;
      }
    }
  }

  /**
   * Parse les données spécifiques qui peuvent être soit un tableau, soit une string JSON
   */
  private parseArrayField(field: string | number[] | undefined): number[] {
    if (!field) return [];
    
    if (Array.isArray(field)) {
      return field as number[];
    }
    
    if (typeof field === 'string') {
      try {
        const parsed = JSON.parse(field);
        if (Array.isArray(parsed)) {
          return parsed.map(v => typeof v === 'number' ? v : parseFloat(v)).filter(v => !isNaN(v));
        }
      } catch {
        return field.split(',').map(v => parseFloat(v.trim())).filter(v => !isNaN(v));
      }
    }
    
    return [];
  }

  /**
   * Prépare les données d'évolution pour les plis
   * Retourne un objet avec les labels (dates) et les datasets (un dataset par pli)
   */
  private preparePlisEvolutionData(): { labels: string[], datasets: any[] } {
    // Filtrer les mesures qui ont des plis avec des valeurs non-nulles
    const mesuresWithPlis = this.filteredMesures.filter(m => {
      const plis = m.donneesSpecifiques?.plis;
      if (!plis) return false;
      const parsed = this.parseArrayField(plis);
      const hasNonZeroValues = parsed.some(v => v > 0);
      return parsed.length > 0 && hasNonZeroValues;
    });

    if (mesuresWithPlis.length < 2) {
      console.log('Not enough measures with plis data:', mesuresWithPlis.length);
      return { labels: [], datasets: [] };
    }

    const labels = mesuresWithPlis.map(m => this.formatDate(m.dateMesure));
    
    const datasets = this.plisNames.map((name, index) => {
      const data = mesuresWithPlis.map(m => {
        const plis = this.parseArrayField(m.donneesSpecifiques?.plis);
        return plis[index] || 0;
      });
      
      const colors = [
        '#3b82f6', '#ef4444', '#10b981', '#f59e0b',
        '#8b5cf6', '#ec4899', '#06b6d4', '#84cc16'
      ];
      
      return {
        label: name,
        data: data,
        borderColor: colors[index % colors.length],
        backgroundColor: 'transparent',
        tension: 0.3,
        fill: false,
        pointBackgroundColor: colors[index % colors.length],
        pointBorderColor: '#ffffff',
        pointBorderWidth: 2,
        pointRadius: 4,
        pointHoverRadius: 6
      };
    });

    return { labels, datasets };
  }

  /**
   * Prépare les données d'évolution pour les mensurations
   * Retourne un objet avec les labels (dates) et les datasets (un dataset par mensuration)
   */
  private prepareMensurationsEvolutionData(): { labels: string[], datasets: any[] } {
    // Filtrer les mesures qui ont des mensurations avec des valeurs non-nulles
    const mesuresWithMensurations = this.filteredMesures.filter(m => {
      const mensurations = m.donneesSpecifiques?.mensurations;
      if (!mensurations) return false;
      const parsed = this.parseArrayField(mensurations);
      const hasNonZeroValues = parsed.some(v => v > 0);
      return parsed.length > 0 && hasNonZeroValues;
    });

    if (mesuresWithMensurations.length < 2) {
      console.log('Not enough measures with mensurations data:', mesuresWithMensurations.length);
      return { labels: [], datasets: [] };
    }

    const labels = mesuresWithMensurations.map(m => this.formatDate(m.dateMesure));
    
    const datasets = this.mensurationsNames.map((name, index) => {
      const data = mesuresWithMensurations.map(m => {
        const mensurations = this.parseArrayField(m.donneesSpecifiques?.mensurations);
        return mensurations[index] || 0;
      });
      
      const colors = [
        '#3b82f6', '#ef4444', '#10b981', '#f59e0b',
        '#8b5cf6', '#ec4899', '#06b6d4', '#84cc16'
      ];
      
      return {
        label: name,
        data: data,
        borderColor: colors[index % colors.length],
        backgroundColor: 'transparent',
        tension: 0.3,
        fill: false,
        pointBackgroundColor: colors[index % colors.length],
        pointBorderColor: '#ffffff',
        pointBorderWidth: 2,
        pointRadius: 4,
        pointHoverRadius: 6
      };
    });

    return { labels, datasets };
  }

  /**
   * Prépare les données pour le graphique des pourcentages de shoot (bar chart) à partir d'une mesure spécifique
   */
  private prepareShootingChartDataFromMeasure(measure: MesureTemporelle | null): { labels: string[], datasets: any[] } {
    if (!measure || !measure.donneesSpecifiques) return { labels: [], datasets: [] };
    
    const data = measure.donneesSpecifiques as Record<string, any>;
    
    const shootingMetrics = [
      { key: 'field_goals_percentage', label: 'Field Goals %', suffix: '%', color: '#3b82f6' },
      { key: 'three_point_percentage', label: '3 Points %', suffix: '%', color: '#ef4444' },
      { key: 'free_throw_percentage', label: 'Lancers Francs %', suffix: '%', color: '#10b981' },
      { key: 'true_shooting_pct', label: 'True Shooting %', suffix: '%', color: '#f59e0b' }
    ];
    
    const validMetrics = shootingMetrics.filter(m => data[m.key] !== undefined && data[m.key] !== null);
    
    if (validMetrics.length === 0) return { labels: [], datasets: [] };
    
    return {
      labels: validMetrics.map(m => m.label),
      datasets: [{
        label: 'Pourcentages de Shoot',
        data: validMetrics.map(m => data[m.key]),
        backgroundColor: validMetrics.map(m => m.color),
        borderColor: validMetrics.map(m => m.color),
        borderWidth: 1,
        borderRadius: 8
      }]
    };
  }

  /**
   * Prépare les données pour le graphique des métriques avancées (bar chart) à partir d'une mesure spécifique
   */
  private prepareAdvancedMetricsChartDataFromMeasure(measure: MesureTemporelle | null): { labels: string[], datasets: any[] } {
    if (!measure || !measure.donneesSpecifiques) return { labels: [], datasets: [] };
    
    const data = measure.donneesSpecifiques as Record<string, any>;
    
    const advancedMetrics = [
      { key: 'per', label: 'PER', suffix: '', color: '#3b82f6' },
      { key: 'game_score', label: 'Game Score', suffix: '', color: '#ef4444' },
      { key: 'efficiency_rating', label: 'Efficiency', suffix: '', color: '#10b981' },
      { key: 'usage_rate', label: 'Usage Rate %', suffix: '%', color: '#f59e0b' },
      { key: 'win_shares', label: 'Win Shares', suffix: '', color: '#8b5cf6' },
      { key: 'box_plus_minus', label: 'BPM', suffix: '', color: '#ec4899' },
      { key: 'value_over_replacement', label: 'VORP', suffix: '', color: '#06b6d4' }
    ];
    
    const validMetrics = advancedMetrics.filter(m => data[m.key] !== undefined && data[m.key] !== null);
    
    if (validMetrics.length === 0) return { labels: [], datasets: [] };
    
    return {
      labels: validMetrics.map(m => m.label),
      datasets: [{
        label: 'Métriques Avancées',
        data: validMetrics.map(m => data[m.key]),
        backgroundColor: validMetrics.map(m => m.color),
        borderColor: validMetrics.map(m => m.color),
        borderWidth: 1,
        borderRadius: 8
      }]
    };
  }

  /**
   * Prépare les données pour le graphique des statistiques par match (radar chart) à partir d'une mesure spécifique
   */
  private preparePerGameStatsChartDataFromMeasure(measure: MesureTemporelle | null): { labels: string[], datasets: any[] } {
    if (!measure || !measure.donneesSpecifiques) return { labels: [], datasets: [] };
    
    const data = measure.donneesSpecifiques as Record<string, any>;
    
    const perGameMetrics = [
      { key: 'steals_per_game', label: 'Interceptions', suffix: '/match' },
      { key: 'blocks_per_game', label: 'Contres', suffix: '/match' },
      { key: 'turnovers_per_game', label: 'Pertes de balle', suffix: '/match' },
      { key: 'fouls_per_game', label: 'Fautes', suffix: '/match' },
      { key: 'points_per_possession', label: 'Points par possession', suffix: '' }
    ];
    
    const validMetrics = perGameMetrics.filter(m => data[m.key] !== undefined && data[m.key] !== null);
    
    if (validMetrics.length === 0) return { labels: [], datasets: [] };
    
    return {
      labels: validMetrics.map(m => m.label),
      datasets: [{
        label: 'Statistiques',
        data: validMetrics.map(m => data[m.key]),
        backgroundColor: 'rgba(59, 130, 246, 0.2)',
        borderColor: '#3b82f6',
        borderWidth: 2,
        pointBackgroundColor: '#3b82f6',
        pointBorderColor: '#ffffff',
        pointBorderWidth: 2,
        pointRadius: 4,
        pointHoverRadius: 6
      }]
    };
  }

  /**
   * Render basketball charts for the selected measure (fixed date)
   */
  private renderBasketballChartsForSelectedMeasure(): void {
    if (!this.isBasketballAthlete) {
      return;
    }
    
    // Destroy existing basketball charts
    if (this.basketballShootingChart) {
      this.basketballShootingChart.destroy();
      this.basketballShootingChart = null;
    }
    if (this.basketballAdvancedMetricsChart) {
      this.basketballAdvancedMetricsChart.destroy();
      this.basketballAdvancedMetricsChart = null;
    }
    if (this.basketballPerGameStatsChart) {
      this.basketballPerGameStatsChart.destroy();
      this.basketballPerGameStatsChart = null;
    }
    
    if (!this.basketballSelectedMeasure) {
      return;
    }
    
    const measure = this.basketballSelectedMeasure;
    const measureDate = this.formatDate(measure.dateMesure);
    
    const createChart = (canvasId: string, config: ChartConfiguration): Chart | null => {
      const canvas = document.getElementById(canvasId) as HTMLCanvasElement;
      if (!canvas) {
        console.warn(`Canvas ${canvasId} not found`);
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
    
    // Graphique des pourcentages de shoot
    const shootingData = this.prepareShootingChartDataFromMeasure(measure);
    if (shootingData.labels.length > 0) {
      this.basketballShootingChart = createChart('basketballShootingChart', {
        type: 'bar',
        data: shootingData,
        options: {
          responsive: true,
          maintainAspectRatio: false,
          scales: {
            y: {
              min: 0,
              max: 100,
              title: {
                display: true,
                text: 'Pourcentage (%)'
              }
            }
          },
          plugins: {
            legend: { display: false },
            title: {
              display: true,
              text: `Pourcentages de Shoot - ${measureDate}`,
              font: { size: 14, weight: 'bold' }
            },
            tooltip: {
              callbacks: {
                label: (context) => {
                  return `${context.raw}%`;
                }
              }
            }
          }
        }
      });
    }
    
    // Graphique des métriques avancées
    const advancedData = this.prepareAdvancedMetricsChartDataFromMeasure(measure);
    if (advancedData.labels.length > 0) {
      this.basketballAdvancedMetricsChart = createChart('basketballAdvancedMetricsChart', {
        type: 'bar',
        data: advancedData,
        options: {
          responsive: true,
          maintainAspectRatio: false,
          plugins: {
            legend: { display: false },
            title: {
              display: true,
              text: `Métriques Avancées - ${measureDate}`,
              font: { size: 14, weight: 'bold' }
            }
          }
        }
      });
    }
    
    // Graphique des statistiques par match (radar chart)
    const perGameData = this.preparePerGameStatsChartDataFromMeasure(measure);
    if (perGameData.labels.length > 0) {
      this.basketballPerGameStatsChart = createChart('basketballPerGameStatsChart', {
        type: 'radar',
        data: perGameData,
        options: {
          responsive: true,
          maintainAspectRatio: false,
          plugins: {
            legend: { position: 'top' },
            title: {
              display: true,
              text: `Statistiques par Match - ${measureDate}`,
              font: { size: 14, weight: 'bold' }
            }
          },
          scales: {
            r: {
              beginAtZero: true,
              ticks: {
                stepSize: 1
              }
            }
          }
        }
      });
    }
  }

  renderCharts(): void {
    if (this.displayMode !== 'dashboard') {
      console.log('Not on dashboard view, skipping chart render');
      return;
    }

    this.destroyCharts();

    const createChart = (canvasId: string, config: ChartConfiguration): Chart | null => {
      const canvas = document.getElementById(canvasId) as HTMLCanvasElement;
      if (!canvas) {
        console.warn(`Canvas ${canvasId} not found`);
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

    // ===================== MEDICAL CHARTS =====================
    if (this.filteredMesures.length > 0) {
      const imcData = this.filteredMesures
        .filter(m => m.imc && m.imc > 0)
        .map(m => ({ date: new Date(m.dateMesure).toLocaleDateString(), value: m.imc as number }));
      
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
              tension: 0.4 
            }] 
          },
          options: { 
            responsive: true, 
            maintainAspectRatio: false, 
            plugins: { 
              legend: { position: 'top' }, 
              title: { display: true, text: `Évolution de l'IMC (${this.getDateRangeLabel()})` } 
            } 
          }
        });
      }

      const mgData = this.filteredMesures
        .filter(m => m.pourcentageMG && m.pourcentageMG > 0)
        .map(m => ({ date: new Date(m.dateMesure).toLocaleDateString(), value: m.pourcentageMG as number }));
      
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
              tension: 0.4 
            }] 
          },
          options: { 
            responsive: true, 
            maintainAspectRatio: false, 
            plugins: { 
              legend: { position: 'top' }, 
              title: { display: true, text: `Évolution du % de Masse Grasse (${this.getDateRangeLabel()})` } 
            } 
          }
        });
      }

      const blessureData = this.filteredMesures
        .filter(m => m.donneesSpecifiques?.pourcentage_blessure && m.donneesSpecifiques.pourcentage_blessure > 0)
        .map(m => ({ 
          date: new Date(m.dateMesure).toLocaleDateString(), 
          value: m.donneesSpecifiques!.pourcentage_blessure as number 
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
              borderWidth: 2
            }] 
          },
          options: { 
            responsive: true, 
            maintainAspectRatio: false, 
            scales: {
              y: {
                min: 0,
                max: 100,
                title: {
                  display: true,
                  text: 'Risque (%)'
                }
              }
            },
            plugins: { 
              legend: { position: 'top' }, 
              title: { display: true, text: `Évolution du Risque de Blessure (${this.getDateRangeLabel()})`, font: { size: 14, weight: 'bold' } },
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
      }
    }

    // ===================== SPORTS CHARTS =====================
    const valeurAthleteData = this.filteredMesures
      .filter(m => m.donneesSpecifiques?.valeur_athlete && m.donneesSpecifiques.valeur_athlete > 0)
      .map(m => ({ 
        date: new Date(m.dateMesure).toLocaleDateString(), 
        value: m.donneesSpecifiques!.valeur_athlete as number 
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
            borderWidth: 2
          }] 
        },
        options: { 
          responsive: true, 
          maintainAspectRatio: false, 
          scales: {
            y: {
              min: 0,
              max: 100,
              title: {
                display: true,
                text: 'Score (0-100)'
              }
            }
          },
          plugins: { 
            legend: { position: 'top' }, 
            title: { display: true, text: `Évolution de la Valeur Athlète (${this.getDateRangeLabel()})`, font: { size: 14, weight: 'bold' } },
            tooltip: {
              callbacks: {
                label: (context) => {
                  return `Valeur: ${context.raw} / 100`;
                }
              }
            }
          } 
        }
      });
    }

    if (this.filteredPerformances.length > 0) {
      const vmaData = this.filteredPerformances
        .filter(p => p.indicateursSpecifiques?.['vma'] && p.indicateursSpecifiques['vma'] > 0)
        .map(p => ({ date: new Date(p.date).toLocaleDateString(), value: p.indicateursSpecifiques!['vma'] as number }));
      
      if (vmaData.length > 0) {
        this.vmaChart = createChart('vmaChart', {
          type: 'line',
          data: { 
            labels: vmaData.map(d => d.date), 
            datasets: [{ 
              label: 'VMA (km/h)', 
              data: vmaData.map(d => d.value), 
              borderColor: '#10b981', 
              backgroundColor: 'rgba(16,185,129,0.1)', 
              fill: true, 
              tension: 0.4 
            }] 
          },
          options: { 
            responsive: true, 
            maintainAspectRatio: false, 
            plugins: { 
              legend: { position: 'top' }, 
              title: { display: true, text: `Évolution de la VMA (${this.getDateRangeLabel()})` } 
            } 
          }
        });
      }

      const vo2Data = this.filteredPerformances
        .filter(p => p.indicateursSpecifiques?.['vo2max'] && p.indicateursSpecifiques['vo2max'] > 0)
        .map(p => ({ date: new Date(p.date).toLocaleDateString(), value: p.indicateursSpecifiques!['vo2max'] as number }));
      
      if (vo2Data.length > 0) {
        this.vo2maxChart = createChart('vo2maxChart', {
          type: 'line',
          data: { 
            labels: vo2Data.map(d => d.date), 
            datasets: [{ 
              label: 'VO2max (ml/kg/min)', 
              data: vo2Data.map(d => d.value), 
              borderColor: '#8b5cf6', 
              backgroundColor: 'rgba(139,92,246,0.1)', 
              fill: true, 
              tension: 0.4 
            }] 
          },
          options: { 
            responsive: true, 
            maintainAspectRatio: false, 
            plugins: { 
              legend: { position: 'top' }, 
              title: { display: true, text: `Évolution du VO2max (${this.getDateRangeLabel()})` } 
            } 
          }
        });
      }
    }

    // ===================== GRAPHIQUES POUR LES PLIS ET MENSURATIONS (Natation ET Football) =====================
    
    // Afficher les graphiques de plis et mensurations pour la natation OU le football
    const shouldShowPlisMensurationsCharts = (this.isSwimmingAthlete || this.isFootballAthlete);
    
    if (shouldShowPlisMensurationsCharts) {
      const sportName = this.isSwimmingAthlete ? 'Natation' : 'Football';
      
      // Graphique des plis
      if (this.hasNonZeroPlisData) {
        const { labels, datasets } = this.preparePlisEvolutionData();
        
        if (labels.length > 0 && datasets.length > 0) {
          this.plisEvolutionChart = createChart('plisEvolutionChart', {
            type: 'line',
            data: {
              labels: labels,
              datasets: datasets
            },
            options: {
              responsive: true,
              maintainAspectRatio: false,
              plugins: {
                legend: { 
                  position: 'top',
                  labels: {
                    font: { size: 11 }
                  }
                },
                title: { 
                  display: true, 
                  text: `Évolution des Plis Cutanés (${sportName} - ${this.getDateRangeLabel()})`,
                  font: { size: 14, weight: 'bold' }
                },
                tooltip: {
                  callbacks: {
                    label: (context) => {
                      return `${context.dataset.label}: ${context.raw} mm`;
                    }
                  }
                }
              },
              scales: {
                y: {
                  title: {
                    display: true,
                    text: 'Épaisseur (mm)'
                  },
                  beginAtZero: true
                },
                x: {
                  title: {
                    display: true,
                    text: 'Date de mesure'
                  }
                }
              }
            }
          });
        }
      }
      
      // Graphique des mensurations
      if (this.hasNonZeroMensurationsData) {
        const { labels, datasets } = this.prepareMensurationsEvolutionData();
        
        if (labels.length > 0 && datasets.length > 0) {
          this.mensurationsEvolutionChart = createChart('mensurationsEvolutionChart', {
            type: 'line',
            data: {
              labels: labels,
              datasets: datasets
            },
            options: {
              responsive: true,
              maintainAspectRatio: false,
              plugins: {
                legend: { 
                  position: 'top',
                  labels: {
                    font: { size: 11 }
                  }
                },
                title: { 
                  display: true, 
                  text: `Évolution des Mensurations (${sportName} - ${this.getDateRangeLabel()})`,
                  font: { size: 14, weight: 'bold' }
                },
                tooltip: {
                  callbacks: {
                    label: (context) => {
                      return `${context.dataset.label}: ${context.raw} cm`;
                    }
                  }
                }
              },
              scales: {
                y: {
                  title: {
                    display: true,
                    text: 'Tour (cm)'
                  },
                  beginAtZero: true
                },
                x: {
                  title: {
                    display: true,
                    text: 'Date de mesure'
                  }
                }
              }
            }
          });
        }
      }
    }

    // ===================== GRAPHIQUES POUR LE BASKETBALL =====================
    // Render basketball charts for the selected measure
    this.renderBasketballChartsForSelectedMeasure();
  }

  destroyCharts(): void {
    if (this.imcChart) { this.imcChart.destroy(); this.imcChart = null; }
    if (this.mgChart) { this.mgChart.destroy(); this.mgChart = null; }
    if (this.blessureChart) { this.blessureChart.destroy(); this.blessureChart = null; }
    if (this.vmaChart) { this.vmaChart.destroy(); this.vmaChart = null; }
    if (this.vo2maxChart) { this.vo2maxChart.destroy(); this.vo2maxChart = null; }
    if (this.valeurAthleteChart) { this.valeurAthleteChart.destroy(); this.valeurAthleteChart = null; }
    if (this.plisEvolutionChart) { this.plisEvolutionChart.destroy(); this.plisEvolutionChart = null; }
    if (this.mensurationsEvolutionChart) { this.mensurationsEvolutionChart.destroy(); this.mensurationsEvolutionChart = null; }
    if (this.basketballShootingChart) { this.basketballShootingChart.destroy(); this.basketballShootingChart = null; }
    if (this.basketballAdvancedMetricsChart) { this.basketballAdvancedMetricsChart.destroy(); this.basketballAdvancedMetricsChart = null; }
    if (this.basketballPerGameStatsChart) { this.basketballPerGameStatsChart.destroy(); this.basketballPerGameStatsChart = null; }
  }

  // ===================== UI HELPERS =====================

  setDisplayMode(mode: 'dashboard' | 'mesures' | 'performances' | 'conseils'): void {
    this.displayMode = mode;
    if (mode === 'conseils') {
      this.applyConseilsFilter();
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

  getEvolutionClass(evolution: number): string {
    return evolution > 0 ? 'positive' : evolution < 0 ? 'negative' : 'neutral';
  }

  getObjectKeys(obj: any): string[] {
    return obj ? Object.keys(obj) : [];
  }

  getIndicatorLabel(key: string): string {
    return this.indicatorLabels[key] || key;
  }

  getIndicatorUnit(key: string): string {
    return this.indicatorUnits[key] || '';
  }

  getIndicatorValue(obj: any, key: string): any {
    return obj ? obj[key] : '';
  }

  getBlessureClass(value: number): string {
    if (value >= 60) return 'text-danger';
    if (value >= 30) return 'text-warning';
    return 'text-success';
  }

  getLatestBlessureValue(): number {
    return this.latestMeasure?.donneesSpecifiques?.pourcentage_blessure || 0;
  }

  getLatestValeurAthleteValue(): number {
    return this.latestMeasure?.donneesSpecifiques?.valeur_athlete || 0;
  }

  goBack(): void {
    this.router.navigate(['/coach/athlete-table']);
  }

  formatDate(date: any): string {
    if (!date) return 'N/A';
    try { return new Date(date).toLocaleDateString('fr-FR', { day: '2-digit', month: '2-digit', year: 'numeric' }); }
    catch { return String(date); }
  }

  formatDateTime(date: any): string {
    if (!date) return 'N/A';
    try { return new Date(date).toLocaleDateString('fr-FR', { day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit' }); }
    catch { return String(date); }
  }

  toggleMedicalCharts(): void {
    this.showMedicalCharts = !this.showMedicalCharts;
    setTimeout(() => this.renderCharts(), 100);
  }

  toggleSportsCharts(): void {
    this.showSportsCharts = !this.showSportsCharts;
    setTimeout(() => this.renderCharts(), 100);
  }
  
  togglePlisMensurationsCharts(): void {
    this.showPlisMensurationsCharts = !this.showPlisMensurationsCharts;
    setTimeout(() => this.renderCharts(), 100);
  }
  
  toggleBasketballCharts(): void {
    this.showBasketballCharts = !this.showBasketballCharts;
    setTimeout(() => this.renderCharts(), 100);
  }
}