// athlete-profile.component.ts - Version complète avec gestion des requêtes

import { Component, OnInit, ElementRef, ViewChild, OnDestroy } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Coach } from '../../models/coach.model';
import { AuthService } from '../../services/auth.service';
import { UserService } from '../../services/user.service';
import { ProfileService, UserProfile } from '../../services/profile.service';
import { ProfileImageService } from '../../services/ProfileImageService';
import { DashboardService } from '../../services/dashboard.service';
import { Performance, MesureTemporelle } from '../../models/athlete-dashboard.model';
import { Subscription } from 'rxjs';

@Component({
  selector: 'app-athlete-profile',
  templateUrl: './athlete-profile.component.html',
  styleUrls: ['./athlete-profile.component.css']
})
export class AthleteProfileComponent implements OnInit, OnDestroy {
  @ViewChild('fileInput') fileInput!: ElementRef;

  athlete!: UserProfile;
  coach: Coach | null = null;
  editMode = false;
  athleteForm!: FormGroup;
  isLoading = true;
  isSaving = false;
  isUploadingImage = false;
  successMessage = '';
  errorMessage = '';
  previewImage: string | null = null;
  selectedFile: File | null = null;
  originalEmail: string = '';
  isLoggingOut: boolean = false; // Empêcher les doubles déconnexions
  
  // Profil Sportif
  sportProfileData: any = null;
  recentPerformances: Performance[] = [];
  recentMesures: MesureTemporelle[] = [];
  currentSportStats: any = null;
  
  private subscriptions: Subscription[] = [];

  constructor(
    private authService: AuthService,
    private userService: UserService,
    private profileService: ProfileService,
    private profileImageService: ProfileImageService,
    private dashboardService: DashboardService,
    private fb: FormBuilder
  ) {}

  ngOnInit(): void {
    this.loadProfile();
  }

  ngOnDestroy(): void {
    this.subscriptions.forEach(sub => sub.unsubscribe());
  }

  // ==================== VALIDATION EMAIL ====================
  
  isValidEmail(email: string): boolean {
    if (!email) return false;
    const emailRegex = /^[^\s@]+@([^\s@]+\.)+[^\s@]+$/;
    return emailRegex.test(email);
  }

  loadProfile(): void {
    const currentUser = this.authService.getCurrentUser();
    
    if (!currentUser || !currentUser.id) {
      this.errorMessage = 'Utilisateur non connecté';
      this.isLoading = false;
      return;
    }

    console.log('Fetching profile for ID:', currentUser.id);

    const profileSub = this.profileService.getMyProfile().subscribe({
      next: (data: UserProfile) => {
        if (this.isLoggingOut) return; // Ne pas traiter si déconnexion en cours
        console.log('Profile data received:', data);
        this.athlete = data;
        this.originalEmail = data.email;
        this.initForm();
        this.loadAssignedCoach();
        this.loadSportProfile();
        this.isLoading = false;
      },
      error: (err) => {
        if (this.isLoggingOut) return;
        console.error('Error loading profile:', err);
        this.errorMessage = 'Impossible de charger le profil';
        this.isLoading = false;
      }
    });
    
    this.subscriptions.push(profileSub);
  }

  loadAssignedCoach(): void {
    if (this.athlete.coachId) {
      const coachSub = this.userService.getAssignedCoachForAthlete(this.athlete.id).subscribe({
        next: (coachData) => {
          if (!this.isLoggingOut) {
            this.coach = coachData;
          }
        },
        error: (err) => {
          console.error('Error loading coach info:', err);
          this.coach = null;
        }
      });
      this.subscriptions.push(coachSub);
    }
  }

  loadSportProfile(): void {
    if (!this.athlete?.id || this.isLoggingOut) return;
    
    const dashboardSub = this.dashboardService.getAthleteCompleteDashboard(this.athlete.id, this.athlete).subscribe({
      next: (data) => {
        if (!this.isLoggingOut) {
          this.recentPerformances = (data.performances || []).slice(0, 5);
          this.recentMesures = (data.mesures || []).slice(0, 5);
          this.calculateSportStats(data);
          console.log('Sport profile loaded:', {
            performances: this.recentPerformances,
            mesures: this.recentMesures,
            stats: this.currentSportStats
          });
        }
      },
      error: (err) => {
        console.error('Error loading sport profile:', err);
      }
    });
    
    this.subscriptions.push(dashboardSub);
  }

  calculateSportStats(data: any): void {
    const specialty = this.athlete?.specialiteAthlete?.toLowerCase() || '';
    
    if (specialty.includes('basket') || specialty.includes('basketball')) {
      const latestPerf = data.performances?.find((p: any) => p.indicateursSpecifiques?.points_par_match);
      this.currentSportStats = {
        points: latestPerf?.indicateursSpecifiques?.points_par_match || 0,
        rebounds: latestPerf?.indicateursSpecifiques?.rebonds_par_match || 0,
        assists: latestPerf?.indicateursSpecifiques?.passes_par_match || 0,
        per: latestPerf?.indicateursSpecifiques?.per || 0
      };
    } else if (specialty.includes('foot') || specialty.includes('football')) {
      const latestPerf = data.performances?.find((p: any) => p.indicateursSpecifiques?.vma);
      this.currentSportStats = {
        vma: latestPerf?.indicateursSpecifiques?.vma || 0,
        vo2max: latestPerf?.indicateursSpecifiques?.vo2max || 0,
        endurance: latestPerf?.endurance || 0
      };
    } else if (specialty.includes('natation') || specialty.includes('nage')) {
      const validPerf = data.performances?.find((p: any) => 
        (p.indicateursSpecifiques?.volume_km_semaine !== undefined && p.indicateursSpecifiques?.volume_km_semaine > 0) ||
        (p.indicateursSpecifiques?.vo2max !== undefined && p.indicateursSpecifiques?.vo2max > 0)
      );
      this.currentSportStats = {
        volumeKm: validPerf?.indicateursSpecifiques?.volume_km_semaine || 35,
        vo2max: validPerf?.indicateursSpecifiques?.vo2max || 0,
        temps100m: validPerf?.indicateursSpecifiques?.temps_100m || 0
      };
    }
  }

  getSportLevel(): string {
    if (!this.athlete?.specialiteAthlete) return 'Débutant';
    const specialty = this.athlete.specialiteAthlete.toLowerCase();
    if (specialty.includes('elite')) return 'Élite';
    if (specialty.includes('pro')) return 'Professionnel';
    return 'Amateur';
  }

  getTotalPerformances(): number {
    return this.recentPerformances.length;
  }

  getTotalMesures(): number {
    return this.recentMesures.length;
  }

  getLatestPerformanceLevel(): string {
    if (this.recentPerformances.length === 0) return 'N/A';
    const latest = this.recentPerformances[0];
    const perfLevel = latest.indicateursSpecifiques?.['performance_level' as keyof typeof latest.indicateursSpecifiques];
    if (perfLevel && typeof perfLevel === 'string') {
      return perfLevel;
    }
    const vma = latest.indicateursSpecifiques?.vma;
    if (vma && vma > 0) {
      if (vma > 16) return 'Excellent';
      if (vma > 14) return 'Bon';
      return 'En progression';
    }
    const per = latest.indicateursSpecifiques?.per;
    if (per && per > 0) {
      if (per > 30) return 'Excellent';
      if (per > 20) return 'Bon';
      return 'En progression';
    }
    const vo2max = latest.indicateursSpecifiques?.vo2max;
    if (vo2max && vo2max > 0) {
      if (vo2max > 55) return 'Excellent';
      if (vo2max > 45) return 'Bon';
      return 'En progression';
    }
    return 'Normal';
  }

  getSportMetrics(): Array<{label: string, value: string | number, unit?: string}> {
    const specialty = this.athlete?.specialiteAthlete?.toLowerCase() || '';
    const metrics = [];
    
    if (specialty.includes('basket') || specialty.includes('basketball')) {
      if (this.currentSportStats?.points && this.currentSportStats.points > 0) 
        metrics.push({ label: 'Points/match', value: this.currentSportStats.points, unit: 'pts' });
      if (this.currentSportStats?.rebounds && this.currentSportStats.rebounds > 0) 
        metrics.push({ label: 'Rebonds/match', value: this.currentSportStats.rebounds, unit: 'reb' });
      if (this.currentSportStats?.assists && this.currentSportStats.assists > 0) 
        metrics.push({ label: 'Passes/match', value: this.currentSportStats.assists, unit: 'pass' });
      if (this.currentSportStats?.per && this.currentSportStats.per > 0) 
        metrics.push({ label: 'PER', value: this.currentSportStats.per, unit: '' });
    } else if (specialty.includes('foot') || specialty.includes('football')) {
      if (this.currentSportStats?.vma && this.currentSportStats.vma > 0) 
        metrics.push({ label: 'VMA', value: this.currentSportStats.vma, unit: 'km/h' });
      if (this.currentSportStats?.vo2max && this.currentSportStats.vo2max > 0) 
        metrics.push({ label: 'VO₂max', value: this.currentSportStats.vo2max, unit: 'ml/kg/min' });
      if (this.currentSportStats?.endurance && this.currentSportStats.endurance > 0) 
        metrics.push({ label: 'Endurance', value: this.currentSportStats.endurance, unit: '/10' });
    } else if (specialty.includes('natation') || specialty.includes('nage')) {
      if (this.currentSportStats?.volumeKm && this.currentSportStats.volumeKm > 0) 
        metrics.push({ label: 'Volume/semaine', value: this.currentSportStats.volumeKm, unit: 'km' });
      if (this.currentSportStats?.vo2max && this.currentSportStats.vo2max > 0) 
        metrics.push({ label: 'VO₂max', value: this.currentSportStats.vo2max, unit: 'ml/kg/min' });
      if (this.currentSportStats?.temps100m && this.currentSportStats.temps100m > 0) 
        metrics.push({ label: '100m', value: this.currentSportStats.temps100m, unit: 's' });
    } 
    
    if (metrics.length === 0) {
      metrics.push({ label: 'Aucune donnée', value: 'Disponible prochainement', unit: '' });
    }
    
    return metrics;
  }

  hasPerformanceData(perf: Performance): boolean {
    if (perf.endurance && perf.endurance > 0) return true;
    if (perf.force && perf.force > 0) return true;
    if (perf.vitesse && perf.vitesse > 0) return true;
    const specs = perf.indicateursSpecifiques;
    if (!specs) return false;
    return !!(specs.vma || specs.vo2max || specs.points_par_match || 
              specs.per || specs.temps_100m || specs.volume_km_semaine ||
              specs.rebonds_par_match || specs.passes_par_match);
  }

  getPerformanceIndicators(perf: Performance): Array<{label: string, value: any, unit: string}> {
    const specs = perf.indicateursSpecifiques;
    const indicators: any[] = [];
    
    if (perf.endurance !== undefined && perf.endurance !== null && perf.endurance > 0) {
      indicators.push({ label: 'Endurance', value: perf.endurance, unit: '/10' });
    }
    if (perf.force !== undefined && perf.force !== null && perf.force > 0) {
      indicators.push({ label: 'Force', value: perf.force, unit: '/10' });
    }
    if (perf.vitesse !== undefined && perf.vitesse !== null && perf.vitesse > 0) {
      indicators.push({ label: 'Vitesse', value: perf.vitesse, unit: 'km/h' });
    }
    
    if (!specs) return indicators;
    
    if (specs.vma && specs.vma > 0) {
      indicators.push({ label: 'VMA', value: specs.vma, unit: 'km/h' });
    }
    if (specs.vo2max && specs.vo2max > 0) {
      indicators.push({ label: 'VO₂max', value: specs.vo2max, unit: 'ml/kg/min' });
    }
    if (specs.distance_yo_yo && specs.distance_yo_yo > 0) {
      indicators.push({ label: 'Yo-Yo', value: specs.distance_yo_yo, unit: 'm' });
    }
    if (specs.points_par_match && specs.points_par_match > 0) {
      indicators.push({ label: 'Points', value: specs.points_par_match, unit: 'pts' });
    }
    if (specs.per && specs.per > 0) {
      indicators.push({ label: 'PER', value: specs.per, unit: '' });
    }
    if (specs.rebonds_par_match && specs.rebonds_par_match > 0) {
      indicators.push({ label: 'Rebonds', value: specs.rebonds_par_match, unit: 'reb' });
    }
    if (specs.passes_par_match && specs.passes_par_match > 0) {
      indicators.push({ label: 'Passes', value: specs.passes_par_match, unit: 'pass' });
    }
    if (specs.contres_par_match && specs.contres_par_match > 0) {
      indicators.push({ label: 'Contres', value: specs.contres_par_match, unit: 'ctr' });
    }
    if (specs.interceptions_par_match && specs.interceptions_par_match > 0) {
      indicators.push({ label: 'Interceptions', value: specs.interceptions_par_match, unit: 'int' });
    }
    if (specs.temps_100m && specs.temps_100m > 0) {
      indicators.push({ label: '100m', value: specs.temps_100m, unit: 's' });
    }
    if (specs.volume_km_semaine && specs.volume_km_semaine > 0) {
      indicators.push({ label: 'Volume/semaine', value: specs.volume_km_semaine, unit: 'km' });
    }
    
    return indicators;
  }

  getIMCEvolution(): string {
    if (this.recentMesures.length < 2) return 'Données insuffisantes';
    const first = this.recentMesures[this.recentMesures.length - 1]?.imc || 0;
    const last = this.recentMesures[0]?.imc || 0;
    if (first === 0) return 'N/A';
    const diff = last - first;
    const percent = (diff / first) * 100;
    if (diff > 0) return `+${percent.toFixed(1)}%`;
    if (diff < 0) return `${percent.toFixed(1)}%`;
    return 'Stable';
  }

  getMGEvolution(): string {
    if (this.recentMesures.length < 2) return 'Données insuffisantes';
    const first = this.recentMesures[this.recentMesures.length - 1]?.pourcentageMG || 0;
    const last = this.recentMesures[0]?.pourcentageMG || 0;
    if (first === 0) return 'N/A';
    const diff = last - first;
    const percent = (diff / first) * 100;
    if (diff > 0) return `+${percent.toFixed(1)}%`;
    if (diff < 0) return `${percent.toFixed(1)}%`;
    return 'Stable';
  }

  getValeurAthleteEvolution(): string {
    if (this.recentMesures.length < 2) return 'Données insuffisantes';
    const first = this.recentMesures[this.recentMesures.length - 1]?.donneesSpecifiques?.valeur_athlete || 0;
    const last = this.recentMesures[0]?.donneesSpecifiques?.valeur_athlete || 0;
    if (first === 0) return 'N/A';
    const diff = last - first;
    const percent = (diff / first) * 100;
    if (diff > 0) return `+${percent.toFixed(1)}%`;
    if (diff < 0) return `${percent.toFixed(1)}%`;
    return 'Stable';
  }

  initForm(): void {
    this.athleteForm = this.fb.group({
      nomComplet: [this.athlete.nomComplet, Validators.required],
      email: [this.athlete.email, [Validators.required, Validators.email]],
      specialiteAthlete: [this.athlete.specialiteAthlete || '', Validators.required],
      motDePass: ['', [Validators.minLength(6)]]
    });
  }

  toggleEdit(): void {
    this.editMode = !this.editMode;
    this.successMessage = '';
    this.errorMessage = '';
    this.previewImage = null;
    this.selectedFile = null;
    
    if (!this.editMode && this.athlete) {
      this.athleteForm.patchValue({
        nomComplet: this.athlete.nomComplet,
        email: this.athlete.email,
        specialiteAthlete: this.athlete.specialiteAthlete,
        motDePass: ''
      });
      this.originalEmail = this.athlete.email;
    }
  }

  triggerImageUpload(): void {
    if (this.editMode) {
      this.fileInput.nativeElement.click();
    }
  }

  onImageSelected(event: any): void {
    const file = event.target.files[0] as File;
    if (file) {
      if (!file.type.startsWith('image/')) {
        this.errorMessage = 'Veuillez sélectionner une image valide';
        return;
      }
      
      if (file.size > 5 * 1024 * 1024) {
        this.errorMessage = 'L\'image ne doit pas dépasser 5 Mo';
        return;
      }

      this.selectedFile = file;
      
      const reader = new FileReader();
      reader.onload = (e: any) => {
        this.previewImage = e.target.result;
      };
      reader.readAsDataURL(file);
    }
  }

  uploadProfileImage(): void {
    if (!this.selectedFile || !this.athlete.id) return;

    this.isUploadingImage = true;
    this.errorMessage = '';

    const uploadSub = this.profileImageService.uploadProfileImage(
      this.athlete.id, 
      this.selectedFile
    ).subscribe({
      next: (response) => {
        this.athlete.imageUrl = response.imageUrl;
        this.athlete.imagePublicId = response.user?.imagePublicId;
        
        this.isUploadingImage = false;
        this.selectedFile = null;
        this.previewImage = null;
        this.successMessage = 'Photo de profil mise à jour avec succès';
        
        const storedUser = localStorage.getItem('user');
        if (storedUser) {
          try {
            const userData = JSON.parse(storedUser);
            userData.imageUrl = response.imageUrl;
            localStorage.setItem('user', JSON.stringify(userData));
          } catch (e) {
            console.error('Error updating localStorage', e);
          }
        }
        
        setTimeout(() => this.successMessage = '', 3000);
      },
      error: (err) => {
        this.isUploadingImage = false;
        this.errorMessage = err.error?.error || 'Erreur lors du téléchargement';
        console.error('Upload error:', err);
      }
    });
    
    this.subscriptions.push(uploadSub);
  }

  handleImageError(event: any): void {
    if (this.athlete) {
      event.target.src = this.getAvatarUrl(this.athlete.nomComplet);
    }
  }

  getAvatarUrl(name: string): string {
    const encodedName = encodeURIComponent(name || 'Athlete');
    return `https://ui-avatars.com/api/?name=${encodedName}&size=150&background=10b981&color=fff&bold=true`;
  }

  onSave(): void {
    if (this.athleteForm.invalid) {
      Object.keys(this.athleteForm.controls).forEach(key => {
        this.athleteForm.get(key)?.markAsTouched();
      });
      return;
    }

    const newEmail = this.athleteForm.get('email')?.value;
    if (!this.isValidEmail(newEmail)) {
      this.errorMessage = 'Veuillez entrer une adresse email valide';
      return;
    }

    this.isSaving = true;
    this.successMessage = '';
    this.errorMessage = '';

    const formValue = { ...this.athleteForm.value };
    if (!formValue.motDePass) {
      delete formValue.motDePass;
    }

    const updateData: any = {
      nomComplet: formValue.nomComplet,
      email: formValue.email,
      role: 'ATHLETE',
      specialiteAthlete: formValue.specialiteAthlete
    };

    if (formValue.motDePass) {
      updateData.motDePass = formValue.motDePass;
    }

    if (this.selectedFile) {
      const uploadSub = this.profileImageService.uploadProfileImage(this.athlete.id, this.selectedFile).subscribe({
        next: (response) => {
          updateData.imageUrl = response.imageUrl;
          updateData.imagePublicId = response.user?.imagePublicId;
          this.updateProfile(updateData);
        },
        error: (err) => {
          this.isSaving = false;
          this.errorMessage = err.error?.error || 'Erreur lors du téléchargement de l\'image';
          this.isUploadingImage = false;
        }
      });
      this.subscriptions.push(uploadSub);
    } else {
      this.updateProfile(updateData);
    }
  }

  updateProfile(updateData: any): void {
    const updateSub = this.profileService.updateMyProfile(updateData).subscribe({
      next: (response) => {
        this.athlete = { ...this.athlete, ...response.user };
        this.originalEmail = response.user.email;
        this.isSaving = false;
        this.editMode = false;
        
        // Vérifier si l'email a changé
        const currentUser = this.authService.getCurrentUser();
        if (currentUser && currentUser.email !== response.user.email && !this.isLoggingOut) {
          this.isLoggingOut = true;
          
          // Email changé - déconnecter l'utilisateur
          this.successMessage = '✅ Email modifié avec succès ! Veuillez vous reconnecter avec votre nouvel email.';
          
          // Nettoyer les subscriptions existantes
          this.subscriptions.forEach(sub => sub.unsubscribe());
          this.subscriptions = [];
          
          // Déconnecter après 2 secondes
          setTimeout(() => {
            this.authService.logout();
          }, 2000);
        } else {
          this.successMessage = 'Profil mis à jour avec succès';
          
          // Mettre à jour localStorage normalement
          const storedUser = localStorage.getItem('user');
          if (storedUser) {
            try {
              const userData = JSON.parse(storedUser);
              const updatedUser = { ...userData, ...response.user };
              localStorage.setItem('user', JSON.stringify(updatedUser));
            } catch (e) {
              console.error('Error updating localStorage', e);
            }
          }
          
          this.selectedFile = null;
          this.loadSportProfile();
        }
        
        setTimeout(() => {
          if (!this.isLoggingOut) {
            this.successMessage = '';
          }
        }, 3000);
      },
      error: (err) => {
        this.isSaving = false;
        let errorMessage = err.error?.message || 'Erreur lors de la mise à jour';
        
        // Vérifier l'erreur d'email dupliqué
        if (errorMessage.toLowerCase().includes('email') && 
            (errorMessage.toLowerCase().includes('déjà') || 
             errorMessage.toLowerCase().includes('already') ||
             errorMessage.toLowerCase().includes('existe'))) {
          this.errorMessage = '❌ Cet email est déjà utilisé par un autre compte. Veuillez choisir un email différent.';
          // Restaurer l'email original
          this.athleteForm.patchValue({ email: this.originalEmail });
        } else {
          this.errorMessage = errorMessage;
        }
        console.error('Update error:', err);
      }
    });
    
    this.subscriptions.push(updateSub);
  }

  isFieldInvalid(fieldName: string): boolean {
    const field = this.athleteForm.get(fieldName);
    return field!.invalid && (field!.dirty || field!.touched);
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
}