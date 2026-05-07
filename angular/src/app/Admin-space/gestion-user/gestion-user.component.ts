import { Component, OnInit } from '@angular/core';
import { forkJoin } from 'rxjs';
import { AdminService, AssignRoleRequest, UserWithRoleDetailsDTO } from '../../services/admin.service';
import { AuthService } from '../../services/auth.service';
import { DocumentService } from '../../services/document.service';
import { ProfileImageService } from '../../services/ProfileImageService';
import { Athlete } from '../../models/athlete.model';
import { Coach } from '../../models/coach.model';
import { StaffMedical } from '../../models/staff-medical.model';
import { Admin } from '../../models/admin.model';
import { User } from '../../models/user.model';

// Interface pour les utilisateurs avec toutes les propriétés possibles
interface UserWithDetails extends UserWithRoleDetailsDTO {
  assignedCoachName?: string;
  assignedStaffName?: string;
}

@Component({
  selector: 'app-gestion-user',
  templateUrl: './gestion-user.component.html',
  styleUrls: ['./gestion-user.component.css']
})
export class GestionUserComponent implements OnInit {

  users: UserWithDetails[] = [];
  allUsers: UserWithDetails[] = [];
  paginatedUsers: UserWithDetails[] = [];

  selectedUser: UserWithDetails | null = null;
  editMode = false;
  originalEmail: string = ''; // Pour stocker l'email original lors de l'édition

  selectedRole: string = 'ALL';
  specialiteFilter: string = '';
  documentFilter: string = 'ALL';

  // Pagination
  currentPage: number = 1;
  itemsPerPage: number = 10;
  totalPages: number = 1;
  pages: number[] = [];

  // Coach assignment
  coachAssignmentMode = false;
  selectedAthlete: any = null;
  availableCoaches: Coach[] = [];
  loadingCoaches = false;
  coachesMap: Map<string, Coach> = new Map();

  // Staff assignment (pour les coaches)
  staffAssignmentMode = false;
  selectedCoach: any = null;
  availableStaff: StaffMedical[] = [];
  loadingStaff = false;
  staffMap: Map<string, StaffMedical> = new Map();

  // Profile image upload
  uploadingImageForUser: UserWithDetails | null = null;
  selectedProfileImage: File | null = null;
  previewImageUrl: string | null = null;

  // Current user role (for permissions)
  currentUserRole: string | null = null;

  // Notification message
  message: { text: string, type: 'success' | 'error' | 'info' } = { text: '', type: 'info' };

  // Delete confirmation modal
  showDeleteModal = false;
  userToDelete: UserWithDetails | null = null;

  // Liste des utilisateurs en attente (PENDING)
  pendingUsers: User[] = [];
  showPendingUsers: boolean = false;

  // Formulaire d'assignation de rôle
  assignRoleMode = false;
  selectedPendingUser: User | null = null;
  assignRoleForm = {
    role: '',
    specialiteAthlete: '',
    specialiteCoach: '',
    specialiteStaff: ''
  };

  // Document verification modals
  showVerifyDocumentModal = false;
  verifyDocumentAction: 'verify' | 'unverify' = 'verify';
  documentToVerify: UserWithDetails | null = null;

  // Document delete modal
  showDeleteDocumentModal = false;
  documentToDelete: UserWithDetails | null = null;

  constructor(
    private adminService: AdminService,
    private authService: AuthService,
    private documentService: DocumentService,
    private profileImageService: ProfileImageService
  ) {}

  ngOnInit(): void {
    this.currentUserRole = this.authService.getCurrentUserRole();
    this.loadAllUsers();
    this.loadPendingUsers();
  }

  // ==================== VALIDATION EMAIL ====================
  
  /**
   * Valider le format d'un email
   */
  isValidEmail(email: string): boolean {
    if (!email) return false;
    const emailRegex = /^[^\s@]+@([^\s@]+\.)+[^\s@]+$/;
    return emailRegex.test(email);
  }

  // ==================== LOAD USERS ====================
  
  loadAllUsers() {
    this.adminService.getAllUsersWithDetails().subscribe({
      next: (enrichedUsers: UserWithRoleDetailsDTO[]) => {
        // Map coaches
        this.coachesMap.clear();
        enrichedUsers.forEach(user => {
          if (user.role === 'COACH' && user.id) {
            this.coachesMap.set(user.id, user as Coach);
          }
        });
        
        // Map staff
        this.staffMap.clear();
        enrichedUsers.forEach(user => {
          if (user.role === 'STAFF' && user.id) {
            this.staffMap.set(user.id, user as StaffMedical);
          }
        });
        
        // Set assigned coach names for athletes
        enrichedUsers.forEach(user => {
          if (user.role === 'ATHLETE' && user.coachId) {
            const coach = this.coachesMap.get(user.coachId);
            (user as any).assignedCoachName = coach ? coach.nomComplet : undefined;
          }
        });
        
        // Set assigned staff names for coaches
        enrichedUsers.forEach(user => {
          if (user.role === 'COACH' && (user as any).staffId) {
            const staff = this.staffMap.get((user as any).staffId);
            (user as any).assignedStaffName = staff ? staff.nomComplet : undefined;
          }
        });
        
        this.allUsers = enrichedUsers as UserWithDetails[];
        this.applyFilters();
      },
      error: (err: any) => {
        this.showMessage('Erreur lors du chargement des utilisateurs', 'error');
        console.error(err);
      }
    });
  }

  findUserById(userId: string): User | undefined {
    return {
      id: userId,
      nomComplet: '',
      email: '',
      motDePass: '',
      active: false,
      verifie: false
    };
  }

  loadPendingUsers() {
    this.adminService.getPendingUsers().subscribe({
      next: (users: User[]) => {
        this.pendingUsers = users;
      },
      error: (err) => {
        console.error('Erreur lors du chargement des utilisateurs en attente:', err);
      }
    });
  }

  // ==================== FILTER ====================
  
  applyFilters() {
    if (this.selectedRole === 'ALL') {
      this.users = [...this.allUsers];
    } else {
      this.users = this.allUsers.filter(u => u.role === this.selectedRole);
    }

    if (this.specialiteFilter.trim() !== '') {
      const value = this.specialiteFilter.toLowerCase();
      this.users = this.users.filter(u => {
        switch (u.role) {
          case 'ATHLETE': return u.specialiteAthlete?.toLowerCase().includes(value);
          case 'COACH': return u.specialiteCoach?.toLowerCase().includes(value);
          case 'STAFF': return u.specialiteStaff?.toLowerCase().includes(value);
          default: return false;
        }
      });
    }

    if (this.documentFilter !== 'ALL') {
      this.users = this.users.filter(u => {
        switch (this.documentFilter) {
          case 'WITH_DOC': return u.documentUrl != null;
          case 'WITHOUT_DOC': return u.documentUrl == null;
          case 'VERIFIED': return u.documentVerified === true;
          case 'PENDING': return u.documentUrl != null && u.documentVerified === false;
          default: return true;
        }
      });
    }

    this.currentPage = 1;
    this.updatePagination();
  }

  // ==================== PAGINATION ====================
  
  updatePagination() {
    this.totalPages = Math.ceil(this.users.length / this.itemsPerPage);
    this.pages = Array.from({ length: this.totalPages }, (_, i) => i + 1);
    
    const startIndex = (this.currentPage - 1) * this.itemsPerPage;
    const endIndex = startIndex + this.itemsPerPage;
    this.paginatedUsers = this.users.slice(startIndex, endIndex);
  }

  goToPage(page: number) {
    if (page >= 1 && page <= this.totalPages) {
      this.currentPage = page;
      this.updatePagination();
    }
  }

  previousPage() {
    if (this.currentPage > 1) {
      this.currentPage--;
      this.updatePagination();
    }
  }

  nextPage() {
    if (this.currentPage < this.totalPages) {
      this.currentPage++;
      this.updatePagination();
    }
  }

  getStartIndex(): number {
    return (this.currentPage - 1) * this.itemsPerPage + 1;
  }

  getEndIndex(): number {
    return Math.min(this.currentPage * this.itemsPerPage, this.users.length);
  }

  getTotalUsers(): number {
    return this.users.length;
  }

  // ==================== PROFILE IMAGE METHODS ====================
  
  triggerImageUpload(user: UserWithDetails): void {
    if (this.currentUserRole === 'ADMIN') {
      this.showMessage('Les administrateurs ne peuvent pas modifier les photos de profil', 'info');
      return;
    }
    
    this.uploadingImageForUser = user;
    const fileInput = document.getElementById(`profile-image-${user.id}`) as HTMLInputElement;
    if (fileInput) {
      fileInput.click();
    }
  }

  onImageSelected(event: Event, user: UserWithDetails): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    
    if (!file) return;

    if (!file.type.startsWith('image/')) {
      this.showMessage('Veuillez sélectionner une image valide', 'error');
      return;
    }

    if (file.size > 5 * 1024 * 1024) {
      this.showMessage('L\'image ne doit pas dépasser 5 Mo', 'error');
      return;
    }

    this.selectedProfileImage = file;
    
    const reader = new FileReader();
    reader.onload = (e: ProgressEvent<FileReader>) => {
      this.previewImageUrl = e.target?.result as string;
      this.uploadProfileImage(user);
    };
    reader.readAsDataURL(file);
  }

  uploadProfileImage(user: UserWithDetails): void {
    if (!this.selectedProfileImage || !user.id) return;

    this.uploadingImageForUser = user;
    
    this.profileImageService.uploadProfileImage(
      user.id, 
      this.selectedProfileImage
    ).subscribe({
      next: (response) => {
        user.imageUrl = response.imageUrl;
        user.imagePublicId = response.user?.imagePublicId;
        
        const index = this.allUsers.findIndex((u: any) => u.id === user.id);
        if (index !== -1) {
          this.allUsers[index].imageUrl = response.imageUrl;
        }
        
        this.uploadingImageForUser = null;
        this.selectedProfileImage = null;
        this.previewImageUrl = null;
        
        this.showMessage('Photo de profil mise à jour avec succès', 'success');
        this.updatePagination();
      },
      error: (err) => {
        this.uploadingImageForUser = null;
        this.showMessage('Erreur lors du téléchargement de l\'image', 'error');
        console.error('Upload error:', err);
      }
    });
  }

  deleteProfileImage(user: UserWithDetails): void {
    if (this.currentUserRole === 'ADMIN') {
      this.showMessage('Les administrateurs ne peuvent pas supprimer les photos de profil', 'info');
      return;
    }

    if (!user.imageUrl) {
      this.showMessage('Aucune photo de profil à supprimer', 'info');
      return;
    }

    if (confirm(`Supprimer la photo de profil de ${user.nomComplet} ?`)) {
      this.profileImageService.deleteProfileImage(user.id!).subscribe({
        next: () => {
          user.imageUrl = undefined;
          user.imagePublicId = undefined;
          
          const index = this.allUsers.findIndex((u: any) => u.id === user.id);
          if (index !== -1) {
            this.allUsers[index].imageUrl = undefined;
          }
          
          this.showMessage('Photo de profil supprimée avec succès', 'info');
          this.updatePagination();
        },
        error: (err) => {
          this.showMessage('Erreur lors de la suppression', 'error');
          console.error('Delete error:', err);
        }
      });
    }
  }

  getAvatarUrl(user: any): string {
    const name = user.nomComplet || 'User';
    const encodedName = encodeURIComponent(name);
    
    const colors: { [key: string]: string } = {
      'ADMIN': '2563eb',
      'ATHLETE': '10b981',
      'COACH': '8b5cf6',
      'STAFF': 'ec4899',
      'PENDING': '64748b'
    };
    
    const color = colors[user.role] || '64748b';
    return `https://ui-avatars.com/api/?name=${encodedName}&size=100&background=${color}&color=fff&bold=true`;
  }

  handleImageError(event: Event, user: any): void {
    const imgElement = event.target as HTMLImageElement;
    if (imgElement) {
      imgElement.src = this.getAvatarUrl(user);
    }
  }

  canEditProfileImage(): boolean {
    return this.currentUserRole !== 'ADMIN';
  }

  canAssignCoach(): boolean {
    return this.currentUserRole === 'ADMIN' || 
           this.currentUserRole === 'STAFF' || 
           this.currentUserRole === 'COACH';
  }

  canAssignStaff(): boolean {
    return this.currentUserRole === 'ADMIN' || 
           this.currentUserRole === 'STAFF' ||
           this.currentUserRole === 'COACH';
  }

  // ==================== DELETE USER WITH MODAL ====================
  
  openDeleteModal(user: UserWithDetails): void {
    this.userToDelete = user;
    this.showDeleteModal = true;
  }

  closeDeleteModal(): void {
    this.showDeleteModal = false;
    this.userToDelete = null;
  }

  confirmDelete(): void {
    if (!this.userToDelete) return;
    
    const user = this.userToDelete;
    const userRole = user.role;
    const userEmail = user.email;
    
    this.showDeleteModal = false;
    this.showMessage('Suppression en cours...', 'info');
    
    this.adminService.deleteUser(user.id!).subscribe({
      next: () => {
        this.showMessage(`${this.getRoleName(userRole)} supprimé avec succès`, 'success');
        
        // Envoyer l'email de suppression
        this.authService.sendAccountDeletedEmail(userEmail).subscribe({
          next: () => console.log('Email de suppression envoyé à', userEmail),
          error: (err: any) => console.error('Erreur envoi email suppression:', err)
        });
        
        // Recharger les listes
        this.loadAllUsers();
        this.loadPendingUsers();
        
        // Rafraîchir la pagination après un court délai
        setTimeout(() => {
          this.updatePagination();
        }, 500);
      },
      error: (err: any) => {
        console.error('Delete error:', err);
        let errorMessage = 'Erreur lors de la suppression';
        if (err.error?.message) {
          errorMessage = err.error.message;
        }
        this.showMessage(errorMessage, 'error');
        this.userToDelete = null;
      }
    });
  }

  getDeleteWarningMessage(): string {
    if (!this.userToDelete) return '';
    
    switch (this.userToDelete.role) {
      case 'ATHLETE':
        return `⚠️ ATTENTION SUPPRESSION DÉFINITIVE ⚠️\n\n` +
               `Vous êtes sur le point de supprimer l'athlète "${this.userToDelete.nomComplet}".\n\n` +
               `Cette action entraînera la suppression définitive de :\n\n` +
               `📊 Son dashboard personnel\n` +
               `📏 Toutes ses mesures temporelles\n` +
               `🏆 Toutes ses performances\n` +
               `💡 Tous ses conseils\n` +
               `📄 Tous ses rapports\n` +
               `🏋️ Sa participation aux séances (retiré des séances)\n\n` +
               `Cette opération est IRRÉVERSIBLE.`;
      case 'COACH':
        return `⚠️ ATTENTION SUPPRESSION DÉFINITIVE ⚠️\n\n` +
               `Vous êtes sur le point de supprimer l'entraîneur "${this.userToDelete.nomComplet}".\n\n` +
               `Cette action entraînera la suppression définitive de :\n\n` +
               `📅 Toutes ses séances d'entraînement\n` +
               `🔗 Toutes ses assignations aux athlètes (retirées)\n\n` +
               `Cette opération est IRRÉVERSIBLE.`;
      case 'STAFF':
        return `⚠️ ATTENTION SUPPRESSION DÉFINITIVE ⚠️\n\n` +
               `Vous êtes sur le point de supprimer le staff médical "${this.userToDelete.nomComplet}".\n\n` +
               `Cette action entraînera la suppression définitive de :\n\n` +
               `💡 Tous les conseils créés\n` +
               `🔗 Toutes ses assignations aux coaches (retirées)\n\n` +
               `Cette opération est IRRÉVERSIBLE.`;
      default:
        return `⚠️ ATTENTION SUPPRESSION DÉFINITIVE ⚠️\n\n` +
               `Vous êtes sur le point de supprimer l'utilisateur "${this.userToDelete.nomComplet}".\n\n` +
               `Cette opération est IRRÉVERSIBLE.`;
    }
  }

  private getRoleName(role: string): string {
    switch (role) {
      case 'ADMIN': return 'Administrateur';
      case 'ATHLETE': return 'Athlète';
      case 'COACH': return 'Entraîneur';
      case 'STAFF': return 'Staff médical';
      default: return 'Utilisateur';
    }
  }

  // ==================== EDIT USER ====================
  
  openEdit(user: UserWithDetails): void {
    const originalUser = this.allUsers.find(u => u.id === user.id);
    
    // Stocker l'email original pour comparaison
    this.originalEmail = user.email || '';
    
    this.selectedUser = {
      ...user,
      specialiteAthlete: originalUser?.specialiteAthlete || user.specialiteAthlete || '',
      specialiteCoach: originalUser?.specialiteCoach || user.specialiteCoach || '',
      specialiteStaff: originalUser?.specialiteStaff || user.specialiteStaff || '',
      codeAthlete: originalUser?.codeAthlete !== undefined ? originalUser.codeAthlete : user.codeAthlete,
      coachId: originalUser?.coachId || user.coachId,
      assignedCoachName: originalUser?.assignedCoachName || user.assignedCoachName,
      assignedStaffName: originalUser?.assignedStaffName || user.assignedStaffName
    };
    
    this.editMode = true;
  }

  cancelEdit(): void {
    this.selectedUser = null;
    this.editMode = false;
    this.originalEmail = '';
  }

  confirmEdit(): void {
    const u = this.selectedUser;
    if (!u || !u.id) return;

    // Vérifier le format de l'email
    if (!u.email) {
      this.showMessage('L\'email est requis', 'error');
      return;
    }

    if (!this.isValidEmail(u.email)) {
      this.showMessage('Veuillez entrer une adresse email valide (exemple: nom@domaine.com)', 'error');
      return;
    }

    const updateData: any = {
        nomComplet: u.nomComplet,
        email: u.email
    };
    
    switch (u.role) {
        case 'ATHLETE':
            updateData.specialiteAthlete = u.specialiteAthlete || '';
            if (u.codeAthlete !== undefined && u.codeAthlete !== null) {
                updateData.codeAthlete = typeof u.codeAthlete === 'string' 
                    ? parseInt(u.codeAthlete, 10) 
                    : u.codeAthlete;
            }
            if (u.coachId) {
                updateData.coachId = u.coachId;
            }
            break;
        case 'COACH':
            updateData.specialiteCoach = u.specialiteCoach || '';
            break;
        case 'STAFF':
            updateData.specialiteStaff = u.specialiteStaff || '';
            break;
        case 'ADMIN':
            break;
    }
    
    this.adminService.updateUserWithRoleDetails(u.id, updateData).subscribe({
        next: (response) => {
            this.showMessage('Utilisateur mis à jour avec succès', 'success');
            this.afterEdit();
        },
        error: (err: any) => {
            // Gestion élégante de l'erreur email dupliqué
            let errorMessage = 'Erreur lors de la mise à jour';
            
            if (err.error?.message) {
                errorMessage = err.error.message;
            } else if (err.message) {
                errorMessage = err.message;
            }
            
            // Vérifier si c'est une erreur d'email dupliqué
            if (errorMessage.toLowerCase().includes('email') && 
                (errorMessage.toLowerCase().includes('déjà') || 
                 errorMessage.toLowerCase().includes('already') ||
                 errorMessage.toLowerCase().includes('existe'))) {
              this.showMessage('❌ Cet email est déjà utilisé par un autre compte. Veuillez choisir un email différent.', 'error');
              // Restaurer l'email original dans le formulaire
              if (this.selectedUser) {
                this.selectedUser.email = this.originalEmail;
              }
            } else {
              this.showMessage(errorMessage, 'error');
            }
            
            console.error(err);
        }
    });
  }

  afterEdit(): void {
    this.cancelEdit();
    this.loadAllUsers();
    this.loadPendingUsers();
  }

  // ==================== ACTIVER / DESACTIVER ====================
  
  toggleActive(user: UserWithDetails): void {
    const newStatus = !user.active;
    
    const action$ = newStatus 
      ? this.adminService.activateUser(user.id!)
      : this.adminService.deactivateUser(user.id!);

    action$.subscribe({
      next: () => {
        const messageType = newStatus ? 'success' : 'error';
        const messageText = newStatus ? 'Utilisateur activé avec succès' : 'Utilisateur désactivé avec succès';
        this.showMessage(messageText, messageType);
        
        if (newStatus) {
          this.authService.sendAccountActivatedEmail(user.email).subscribe({
            next: () => console.log('Email d\'activation envoyé à', user.email),
            error: (err: any) => console.error('Erreur envoi email activation:', err)
          });
        } else {
          this.authService.sendAccountDeactivatedEmail(user.email).subscribe({
            next: () => console.log('Email de désactivation envoyé à', user.email),
            error: (err: any) => console.error('Erreur envoi email désactivation:', err)
          });
        }
        
        this.loadAllUsers();
        this.loadPendingUsers();
      },
      error: (err: any) => {
        this.showMessage('Erreur lors de la mise à jour du statut', 'error');
        console.error(err);
      }
    });
  }

  // ==================== ASSIGN ROLE ====================
  
  openAssignRole(user: User): void {
    this.selectedPendingUser = user;
    this.assignRoleMode = true;
    this.assignRoleForm = {
      role: '',
      specialiteAthlete: '',
      specialiteCoach: '',
      specialiteStaff: ''
    };
  }

  closeAssignRole(): void {
    this.assignRoleMode = false;
    this.selectedPendingUser = null;
  }

  submitAssignRole(): void {
    if (!this.selectedPendingUser || !this.assignRoleForm.role) {
        this.showMessage('Veuillez sélectionner un rôle', 'error');
        return;
    }

    const userId = this.selectedPendingUser.id!;
    const userEmail = this.selectedPendingUser.email;

    const token = this.authService.getToken();
    if (!token) {
        this.showMessage('Session expirée. Veuillez vous reconnecter.', 'error');
        this.authService.logout();
        return;
    }

    const request: AssignRoleRequest = {
        role: this.assignRoleForm.role
    };

    switch (this.assignRoleForm.role) {
        case 'ATHLETE':
            request.specialiteAthlete = this.assignRoleForm.specialiteAthlete;
            break;
        case 'COACH':
            request.specialiteCoach = this.assignRoleForm.specialiteCoach;
            break;
        case 'STAFF':
            request.specialiteStaff = this.assignRoleForm.specialiteStaff;
            break;
    }

    this.adminService.assignRole(userId, request).subscribe({
        next: (assignedUser) => {
            this.adminService.activateUser(userId).subscribe({
                next: () => {
                    this.showMessage('Rôle assigné et compte activé avec succès', 'success');
                    
                    if (userEmail) {
                        this.authService.sendAccountActivatedEmail(userEmail).subscribe({
                            next: () => console.log('Email d\'activation envoyé à', userEmail),
                            error: (err: any) => console.error('Erreur envoi email activation:', err)
                        });
                    }
                    
                    this.closeAssignRole();
                    this.loadPendingUsers();
                    this.loadAllUsers();
                },
                error: (err) => {
                    console.error('Erreur lors de l\'activation:', err);
                    this.showMessage('Rôle assigné mais erreur lors de l\'activation du compte', 'error');
                    this.closeAssignRole();
                    this.loadPendingUsers();
                    this.loadAllUsers();
                }
            });
        },
        error: (err) => {
            console.error('Assign role error:', err);
            if (err.status === 401) {
                this.showMessage('Session expirée. Veuillez vous reconnecter.', 'error');
                this.authService.logout();
            } else {
                this.showMessage(err.error?.message || 'Erreur lors de l\'assignation du rôle', 'error');
            }
        }
    });
  }

  // ==================== COACH ASSIGNMENT (pour athlètes) ====================
  
  openCoachAssignment(athlete: any): void {
    this.selectedAthlete = athlete;
    this.coachAssignmentMode = true;
    if (athlete.id) {
      this.loadAvailableCoaches(athlete.id);
    }
  }

  loadAvailableCoaches(athleteId: string): void {
    this.loadingCoaches = true;
    
    const userRole = this.authService.getCurrentUserRole();
    
    let coachesObservable;
    if (userRole === 'STAFF') {
      coachesObservable = this.adminService.getAvailableCoachesForAthleteStaff(athleteId);
    } else {
      coachesObservable = this.adminService.getCoachesBySpecialty(athleteId);
    }
    
    coachesObservable.subscribe({
      next: (coaches: Coach[]) => {
        this.availableCoaches = coaches;
        this.loadingCoaches = false;
      },
      error: (err: any) => {
        this.showMessage('Erreur lors du chargement des coaches', 'error');
        console.error(err);
        this.availableCoaches = [];
        this.loadingCoaches = false;
      }
    });
  }

  assignCoach(coach: Coach): void {
    if (!this.selectedAthlete?.id || !coach.id) return;

    const userRole = this.authService.getCurrentUserRole();
    let assignObservable;
    
    if (userRole === 'STAFF') {
      assignObservable = this.adminService.assignCoachStaff(this.selectedAthlete.id, coach.id);
    } else {
      assignObservable = this.adminService.assignCoach(this.selectedAthlete.id, coach.id);
    }

    assignObservable.subscribe({
      next: (updatedAthlete: Athlete) => {
        const index = this.allUsers.findIndex((u: any) => u.id === updatedAthlete.id);
        if (index !== -1) {
          this.allUsers[index] = {
            ...this.allUsers[index],
            coachId: coach.id,
            assignedCoachName: coach.nomComplet
          } as UserWithDetails;
        }

        if (this.selectedAthlete) {
          this.selectedAthlete.coachId = coach.id;
          this.selectedAthlete.assignedCoachName = coach.nomComplet;
        }

        this.applyFilters();
        if (this.selectedAthlete?.id) {
          this.loadAvailableCoaches(this.selectedAthlete.id);
        }
        this.showMessage('Coach assigné avec succès', 'success');
      },
      error: (err: any) => {
        this.showMessage('Erreur lors de l\'assignation du coach', 'error');
        console.error(err);
      }
    });
  }

  removeCoachAssignment(): void {
    if (!this.selectedAthlete?.id) return;

    const userRole = this.authService.getCurrentUserRole();
    let removeObservable;
    
    if (userRole === 'STAFF') {
      removeObservable = this.adminService.removeCoachStaff(this.selectedAthlete.id);
    } else {
      removeObservable = this.adminService.removeCoach(this.selectedAthlete.id);
    }

    removeObservable.subscribe({
      next: (updatedAthlete: Athlete) => {
        const index = this.allUsers.findIndex((u: any) => u.id === updatedAthlete.id);
        if (index !== -1) {
          this.allUsers[index] = { 
            ...this.allUsers[index],
            coachId: undefined,
            assignedCoachName: undefined
          } as UserWithDetails;
        }
        if (this.selectedAthlete) {
          this.selectedAthlete.coachId = undefined;
          this.selectedAthlete.assignedCoachName = undefined;
        }

        this.applyFilters();
        if (this.selectedAthlete?.id) {
          this.loadAvailableCoaches(this.selectedAthlete.id);
        }
        this.showMessage('Assignation de coach retirée', 'info');
      },
      error: (err: any) => {
        this.showMessage('Erreur lors du retrait du coach', 'error');
        console.error(err);
      }
    });
  }

  getAssignedCoachName(coachId: string | undefined): string {
    if (!coachId) return '';
    const coach = this.coachesMap.get(coachId);
    return coach ? coach.nomComplet : '';
  }

  closeCoachAssignment(): void {
    this.coachAssignmentMode = false;
    this.selectedAthlete = null;
    this.availableCoaches = [];
  }

  // ==================== STAFF ASSIGNMENT (pour coaches) ====================
  
  openStaffAssignment(coach: any): void {
    this.selectedCoach = coach;
    this.staffAssignmentMode = true;
    if (coach.id) {
      this.loadAvailableStaff(coach.id);
    }
  }

  loadAvailableStaff(coachId: string): void {
    this.loadingStaff = true;
    
    const userRole = this.authService.getCurrentUserRole();
    
    let staffObservable;
    if (userRole === 'ADMIN') {
      staffObservable = this.adminService.getAvailableStaffForCoachAdmin(coachId);
    } else {
      staffObservable = this.adminService.getAvailableStaffForCoach(coachId);
    }
    
    staffObservable.subscribe({
      next: (staff: StaffMedical[]) => {
        if (this.selectedCoach?.specialiteCoach) {
          const coachSpecialty = this.selectedCoach.specialiteCoach;
          this.availableStaff = staff.filter(s => 
            s.specialiteStaff?.toLowerCase() === coachSpecialty.toLowerCase()
          );
        } else {
          this.availableStaff = staff;
        }
        this.loadingStaff = false;
      },
      error: (err: any) => {
        this.showMessage('Erreur lors du chargement des staffs', 'error');
        console.error(err);
        this.availableStaff = [];
        this.loadingStaff = false;
      }
    });
  }

  assignStaff(staff: StaffMedical): void {
    if (!this.selectedCoach?.id || !staff.id) return;

    this.adminService.assignStaffToCoach(this.selectedCoach.id, staff.id).subscribe({
      next: (updatedCoach: Coach) => {
        const index = this.allUsers.findIndex((u: any) => u.id === updatedCoach.id);
        if (index !== -1) {
          this.allUsers[index] = {
            ...this.allUsers[index],
            assignedStaffName: staff.nomComplet
          } as UserWithDetails;
        }

        if (this.selectedCoach) {
          this.selectedCoach.assignedStaffName = staff.nomComplet;
        }

        this.applyFilters();
        if (this.selectedCoach?.id) {
          this.loadAvailableStaff(this.selectedCoach.id);
        }
        this.showMessage('Staff assigné avec succès', 'success');
      },
      error: (err: any) => {
        this.showMessage('Erreur lors de l\'assignation du staff', 'error');
        console.error(err);
      }
    });
  }

  removeStaffAssignment(): void {
    if (!this.selectedCoach?.id) return;

    this.adminService.removeStaffFromCoach(this.selectedCoach.id).subscribe({
      next: (updatedCoach: Coach) => {
        const index = this.allUsers.findIndex((u: any) => u.id === updatedCoach.id);
        if (index !== -1) {
          this.allUsers[index] = { 
            ...this.allUsers[index],
            assignedStaffName: undefined
          } as UserWithDetails;
        }
        if (this.selectedCoach) {
          this.selectedCoach.assignedStaffName = undefined;
        }

        this.applyFilters();
        if (this.selectedCoach?.id) {
          this.loadAvailableStaff(this.selectedCoach.id);
        }
        this.showMessage('Assignation de staff retirée', 'info');
      },
      error: (err: any) => {
        this.showMessage('Erreur lors du retrait du staff', 'error');
        console.error(err);
      }
    });
  }

  getAssignedStaffName(staffId: string | undefined): string {
    if (!staffId) return '';
    const staff = this.staffMap.get(staffId);
    return staff ? staff.nomComplet : '';
  }

  closeStaffAssignment(): void {
    this.staffAssignmentMode = false;
    this.selectedCoach = null;
    this.availableStaff = [];
  }

  // ==================== DOCUMENT METHODS WITH MODALS ====================
  
  viewDocument(user: UserWithDetails): void {
    if (!user.documentUrl) {
      this.showMessage('Aucun document disponible', 'info');
      return;
    }
    
    this.documentService.viewDocument(user.id!);
  }

  downloadDocument(user: UserWithDetails): void {
    if (!user.documentUrl) {
      this.showMessage('Aucun document disponible', 'info');
      return;
    }
    
    this.documentService.downloadDocument(user.id!);
  }

  // Open verify document modal
  openVerifyDocumentModal(user: UserWithDetails): void {
    this.documentToVerify = user;
    this.verifyDocumentAction = 'verify';
    this.showVerifyDocumentModal = true;
  }

  // Open unverify document modal
  openUnverifyDocumentModal(user: UserWithDetails): void {
    this.documentToVerify = user;
    this.verifyDocumentAction = 'unverify';
    this.showVerifyDocumentModal = true;
  }

  // Close verify/unverify modal
  closeVerifyDocumentModal(): void {
    this.showVerifyDocumentModal = false;
    this.documentToVerify = null;
    this.verifyDocumentAction = 'verify';
  }

  // Confirm verify/unverify document
  confirmVerifyDocument(): void {
    if (!this.documentToVerify) return;
    
    const verified = this.verifyDocumentAction === 'verify';
    
    this.documentService.verifyDocument(this.documentToVerify.id!, verified).subscribe({
      next: () => {
        this.documentToVerify!.documentVerified = verified;
        this.showMessage(
          verified ? 'Document vérifié avec succès' : 'Vérification du document retirée', 
          'success'
        );
        this.closeVerifyDocumentModal();
        this.applyFilters();
      },
      error: (err: any) => {
        this.showMessage('Erreur lors de la vérification du document', 'error');
        console.error(err);
        this.closeVerifyDocumentModal();
      }
    });
  }

  // Open delete document modal
  openDeleteDocumentModal(user: UserWithDetails): void {
    if (!user.documentUrl) {
      this.showMessage('Aucun document à supprimer', 'info');
      return;
    }
    this.documentToDelete = user;
    this.showDeleteDocumentModal = true;
  }

  // Close delete document modal
  closeDeleteDocumentModal(): void {
    this.showDeleteDocumentModal = false;
    this.documentToDelete = null;
  }

  // Confirm delete document
  confirmDeleteDocument(): void {
    if (!this.documentToDelete) return;
    
    const user = this.documentToDelete;
    
    this.documentService.deleteDocument(user.id!).subscribe({
      next: () => {
        user.documentUrl = undefined;
        user.documentName = undefined;
        user.documentVerified = false;
        user.documentUploadDate = undefined;
        this.showMessage('Document supprimé avec succès', 'info');
        this.closeDeleteDocumentModal();
        this.loadAllUsers();
      },
      error: (err: any) => {
        this.showMessage('Erreur lors de la suppression du document', 'error');
        console.error(err);
        this.closeDeleteDocumentModal();
      }
    });
  }

  // ==================== PENDING USER DOCUMENT METHODS ====================
  
  viewPendingUserDocument(user: User): void {
    if (!user.documentUrl) {
      this.showMessage('Aucun document disponible pour cet utilisateur', 'info');
      return;
    }
    
    this.documentService.viewDocument(user.id!);
  }

  downloadPendingUserDocument(user: User): void {
    if (!user.documentUrl) {
      this.showMessage('Aucun document disponible pour cet utilisateur', 'info');
      return;
    }
    
    this.documentService.downloadDocument(user.id!);
  }

  getDocumentStatus(user: UserWithDetails | User): string {
    if (!user.documentUrl) return 'Non fourni';
    return user.documentVerified ? 'Vérifié' : 'En attente';
  }

  getDocumentStatusClass(user: UserWithDetails | User): string {
    if (!user.documentUrl) return 'missing';
    return user.documentVerified ? 'verified' : 'pending';
  }

  getDocumentIcon(user: UserWithDetails | User): string {
    if (!user.documentUrl) return 'bi-file-earmark-x';
    if (user.documentVerified) return 'bi-file-earmark-check-fill';
    return 'bi-file-earmark-excel';
  }

  // ==================== NOTIFICATION MESSAGE ====================
  
  showMessage(text: string, type: 'success' | 'error' | 'info' = 'info', duration = 4000): void {
    this.message = { text, type };
    setTimeout(() => this.clearMessage(), duration);
  }

  clearMessage(): void {
    this.message.text = '';
  }

  getPendingUserAvatarUrl(user: User): string {
    return this.getAvatarUrl({
      nomComplet: user.nomComplet,
      role: 'PENDING',
      email: user.email
    });
  }
}