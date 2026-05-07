// gestion-seance.component.ts
import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { UserService } from '../../services/user.service';
import { EmailService } from '../../services/email.service';
import { Seance } from '../../models/seance.model';
import { Athlete } from '../../models/athlete.model';
import { User } from '../../models/user.model';

@Component({
  selector: 'app-gestion-seance',
  templateUrl: './gestion-seance.component.html',
  styleUrls: ['./gestion-seance.component.css']
})
export class GestionSeanceComponent implements OnInit {
  athleteId: string | null = null;
  athlete: Athlete | null = null;
  seances: Seance[] = [];
  loading = false;
  editMode = false;
  selectedSeance: Seance = this.getEmptySeance();
  coachId: string | null = null;
  exercisesString: string = '';
  
  filterType: string = 'ALL';
  showEmailModal = false;
  emailStartDate: Date | null = null;
  emailEndDate: Date | null = null;
  sendingEmail = false;
  totalSeances = 0;
  completedSeances = 0;
  pendingSeances = 0;
  message: { text: string; type: 'success' | 'error' | 'info' } = { text: '', type: 'info' };
  
  // Delete modal properties
  showDeleteModal = false;
  seanceToDelete: Seance | null = null;
  deleting = false;

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private userService: UserService,
    private emailService: EmailService
  ) { }

  ngOnInit(): void {
    this.route.parent?.paramMap.subscribe(params => {
      this.athleteId = params.get('id');
      this.coachId = this.userService.getCurrentUserId();

      if (this.athleteId) {
        this.loadAthleteInfo();
        this.loadSeances();
      } else {
        this.showMessage('Erreur: ID de l\'athlète introuvable', 'error');
      }
    });
  }

  getEmptySeance(): Seance {
    return {
      titre: '',
      date: new Date(),
      heure: '',
      duree: 60,
      intensite: 50,
      typeSeance: 'Cardio',
      exercices: [],
      notes: '',
      completed: false
    };
  }

  loadAthleteInfo(): void {
    this.userService.getAthleteProfile(this.athleteId!).subscribe({
      next: (athleteData) => {
        this.athlete = athleteData;
        
        const coachId = this.userService.getCurrentUserId();
        if (coachId) {
          this.userService.getAthletesByCoachId(coachId).subscribe({
            next: (athletes) => {
              const completeAthlete = athletes.find(a => a.id === this.athleteId);
              if (completeAthlete && this.athlete) {
                this.athlete.email = completeAthlete.email;
                this.athlete.nomComplet = completeAthlete.nomComplet;
              }
            },
            error: (err) => {
              console.error('Error loading complete athlete data:', err);
            }
          });
        }
      },
      error: (error: any) => {
        console.error(error);
        this.showMessage('Erreur lors du chargement de l\'athlète', 'error');
      }
    });
  }

  loadSeances(): void {
    this.loading = true;
    this.userService.getSeancesByAthleteId(this.athleteId!).subscribe({
      next: (data) => {
        this.seances = data;
        this.updateStatistics();
        this.loading = false;
      },
      error: (error: any) => {
        console.error(error);
        this.loading = false;
        this.showMessage('Erreur lors du chargement des séances', 'error');
      }
    });
  }

  updateStatistics(): void {
    this.totalSeances = this.seances.length;
    this.completedSeances = this.seances.filter(s => s.completed === true).length;
    this.pendingSeances = this.totalSeances - this.completedSeances;
  }

  get filteredSeances(): Seance[] {
    if (this.filterType === 'ALL') return this.seances;
    return this.seances.filter(s => s.typeSeance === this.filterType);
  }

  get seanceTypes(): string[] {
    const types = new Set(this.seances.map(s => s.typeSeance));
    return Array.from(types);
  }

  openCreateModal(): void {
    this.selectedSeance = this.getEmptySeance();
    this.exercisesString = '';
    this.editMode = true;
  }

  openEditModal(seance: Seance): void {
    this.selectedSeance = { ...seance };
    this.exercisesString = seance.exercices?.join(', ') || '';
    this.editMode = true;
  }

  cancelEdit(): void {
    this.editMode = false;
    this.selectedSeance = this.getEmptySeance();
    this.exercisesString = '';
  }

  updateExercises(event: any): void {
    const inputValue = event.target.value;
    this.selectedSeance.exercices = inputValue ? inputValue.split(',').map((e: string) => e.trim()) : [];
  }

  saveSeance(): void {
    if (!this.coachId || !this.athleteId) {
      this.showMessage('ID coach ou athlète introuvable', 'error');
      return;
    }

    if (!this.selectedSeance.titre || !this.selectedSeance.date) {
      this.showMessage('Veuillez remplir tous les champs obligatoires', 'error');
      return;
    }

    const seanceToSave = { ...this.selectedSeance, athletes: [{ id: this.athleteId }] };

    if (this.selectedSeance.idSeanceEntrainement) {
      this.userService.updateSeance(this.coachId, this.selectedSeance.idSeanceEntrainement, seanceToSave)
        .subscribe({
          next: () => {
            this.cancelEdit();
            this.loadSeances();
            this.showMessage('Séance modifiée avec succès', 'success');
          },
          error: (error: any) => {
            console.error(error);
            this.showMessage('Erreur lors de la modification de la séance', 'error');
          }
        });
    } else {
      this.userService.createSeance(this.coachId, seanceToSave)
        .subscribe({
          next: () => {
            this.cancelEdit();
            this.loadSeances();
            this.showMessage('Séance créée avec succès', 'success');
          },
          error: (error: any) => {
            console.error(error);
            this.showMessage('Erreur lors de la création de la séance', 'error');
          }
        });
    }
  }

  // Open delete confirmation modal
  openDeleteModal(seance: Seance): void {
    this.seanceToDelete = seance;
    this.showDeleteModal = true;
  }

  // Close delete confirmation modal
  closeDeleteModal(): void {
    this.showDeleteModal = false;
    this.seanceToDelete = null;
    this.deleting = false;
  }

  // Confirm and execute deletion
  confirmDelete(): void {
    if (!this.seanceToDelete || !this.seanceToDelete.idSeanceEntrainement || !this.coachId) {
      this.showMessage('Impossible de supprimer cette séance', 'error');
      this.closeDeleteModal();
      return;
    }

    this.deleting = true;
    const seanceId = this.seanceToDelete.idSeanceEntrainement;
    const seanceTitle = this.seanceToDelete.titre;

    this.userService.deleteSeance(this.coachId, seanceId).subscribe({
      next: () => {
        this.deleting = false;
        this.closeDeleteModal();
        this.loadSeances();
        this.showMessage(`Séance "${seanceTitle}" supprimée avec succès`, 'success');
      },
      error: (error: any) => {
        console.error(error);
        this.deleting = false;
        this.closeDeleteModal();
        this.showMessage('Erreur lors de la suppression de la séance', 'error');
      }
    });
  }

  toggleComplete(seance: Seance): void {
    if (!seance.idSeanceEntrainement) return;

    this.userService.toggleSeanceComplete(seance.idSeanceEntrainement).subscribe({
      next: (updatedSeance) => {
        const index = this.seances.findIndex(s => s.idSeanceEntrainement === updatedSeance.idSeanceEntrainement);
        if (index !== -1) {
          this.seances[index] = updatedSeance;
          this.updateStatistics();
        }
        this.showMessage('Statut mis à jour', 'success');
      },
      error: (error: any) => {
        console.error(error);
        this.showMessage('Erreur lors du changement de statut', 'error');
      }
    });
  }

  openEmailModal(): void {
    if (this.seances.length === 0) {
      this.showMessage('Aucune séance à envoyer', 'error');
      return;
    }
    
    if (!this.athlete?.email) {
      this.showMessage('Cet athlète n\'a pas d\'adresse email enregistrée', 'error');
      return;
    }
    
    this.showEmailModal = true;
    this.emailStartDate = null;
    this.emailEndDate = null;
  }

  closeEmailModal(): void {
    this.showEmailModal = false;
  }

  // New method to check if date range is valid
  isDateRangeValid(): boolean {
    if (!this.emailStartDate || !this.emailEndDate) {
      return false;
    }
    
    const startDate = new Date(this.emailStartDate);
    const endDate = new Date(this.emailEndDate);
    
    // Check if end date is not before start date
    return endDate >= startDate;
  }

  sendSeancesPlan(): void {
    if (!this.athleteId || !this.athlete) {
      this.showMessage('Informations de l\'athlète manquantes', 'error');
      return;
    }

    if (!this.athlete.email || this.athlete.email.trim() === '') {
      this.showMessage('Cet athlète n\'a pas d\'adresse email enregistrée', 'error');
      return;
    }

    if (this.seances.length === 0) {
      this.showMessage('Aucune séance à envoyer', 'error');
      return;
    }

    // Validate date range before sending
    if (!this.emailStartDate || !this.emailEndDate) {
      this.showMessage('Veuillez sélectionner une période valide (date de début et date de fin)', 'error');
      return;
    }

    const startDate = new Date(this.emailStartDate);
    const endDate = new Date(this.emailEndDate);
    
    if (endDate < startDate) {
      this.showMessage('La date de fin ne peut pas être antérieure à la date de début', 'error');
      return;
    }

    this.sendingEmail = true;
    const currentUser = JSON.parse(localStorage.getItem('user') || '{}');
    const coachName = currentUser?.nomComplet || 'Votre coach';

    this.emailService.sendSeancesPlan(
      this.athleteId,
      coachName,
      this.emailStartDate,
      this.emailEndDate
    ).subscribe({
      next: (response) => {
        this.sendingEmail = false;
        this.closeEmailModal();
        this.showMessage(response.message || 'Planning envoyé avec succès !', 'success');
      },
      error: (error) => {
        this.sendingEmail = false;
        console.error('Full error object:', error);
        let errorMsg = 'Erreur lors de l\'envoi du planning';
        if (error.error && error.error.message) {
          errorMsg = error.error.message;
        } else if (error.message) {
          errorMsg = error.message;
        }
        this.showMessage(errorMsg, 'error');
      }
    });
  }

  getExercisesString(exercices: string[] | undefined): string {
    if (!exercices || exercices.length === 0) return '-';
    return exercices.join(', ');
  }

  formatDate(date: Date | undefined): string {
    if (!date) return '-';
    return new Date(date).toLocaleDateString('fr-FR', {
      day: '2-digit',
      month: '2-digit',
      year: 'numeric'
    });
  }

  formatDateForDisplay(date: Date | null): string {
    if (!date) return '...';
    return new Date(date).toLocaleDateString('fr-FR', {
      day: '2-digit',
      month: '2-digit',
      year: 'numeric'
    });
  }

  getIntensityColor(intensite: number | undefined): string {
    if (!intensite) return '#6b7280';
    if (intensite <= 30) return '#10b981';
    if (intensite <= 60) return '#f59e0b';
    if (intensite <= 80) return '#f97316';
    return '#ef4444';
  }

  goBack(): void {
    this.router.navigate(['/coach/athlete-table']);
  }

  showMessage(text: string, type: 'success' | 'error' | 'info' = 'info', duration = 4000) {
    this.message = { text, type };
    setTimeout(() => this.clearMessage(), duration);
  }

  clearMessage() {
    this.message.text = '';
  }
}