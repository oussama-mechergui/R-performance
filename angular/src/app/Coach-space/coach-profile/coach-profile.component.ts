import { Component, OnInit, ElementRef, ViewChild, OnDestroy } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Athlete } from '../../models/athlete.model';
import { AuthService } from '../../services/auth.service';
import { UserService } from '../../services/user.service';
import { ProfileService, UserProfile } from '../../services/profile.service';
import { ProfileImageService } from '../../services/ProfileImageService';
import { Subscription } from 'rxjs';

@Component({
  selector: 'app-coach-profile',
  templateUrl: './coach-profile.component.html',
  styleUrls: ['./coach-profile.component.css']
})
export class CoachProfileComponent implements OnInit, OnDestroy {
  @ViewChild('fileInput') fileInput!: ElementRef;

  coach!: UserProfile;
  athletes: Athlete[] = [];
  editMode = false;
  coachForm!: FormGroup;
  isLoading = true;
  isSaving = false;
  isUploadingImage = false;
  successMessage = '';
  errorMessage = '';
  previewImage: string | null = null;
  selectedFile: File | null = null;
  originalEmail: string = '';
  isLoggingOut: boolean = false;
  athleteCount: number = 0;
  
  private subscriptions: Subscription[] = [];

  constructor(
    private authService: AuthService,
    private userService: UserService,
    private profileService: ProfileService,
    private profileImageService: ProfileImageService,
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

    console.log('Fetching coach profile for ID:', currentUser.id);

    const profileSub = this.profileService.getMyProfile().subscribe({
      next: (data: UserProfile) => {
        if (this.isLoggingOut) return;
        console.log('Coach profile data received:', data);
        this.coach = data;
        this.originalEmail = data.email;
        this.initForm();
        this.loadAthletes();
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

  loadAthletes(): void {
    if (this.coach && this.coach.id && !this.isLoggingOut) {
      const athletesSub = this.userService.getAthletesByCoachId(this.coach.id).subscribe({
        next: (data: Athlete[]) => {
          if (!this.isLoggingOut) {
            this.athletes = data;
            this.athleteCount = data.length;
          }
        },
        error: (err) => {
          console.error('Error loading athletes:', err);
          this.athleteCount = 0;
        }
      });
      
      this.subscriptions.push(athletesSub);
    }
  }

  initForm(): void {
    this.coachForm = this.fb.group({
      nomComplet: [this.coach.nomComplet, Validators.required],
      email: [this.coach.email, [Validators.required, Validators.email]],
      specialiteCoach: [this.coach.specialiteCoach || '', Validators.required],
      motDePass: ['', [Validators.minLength(6)]]
    });
  }

  toggleEdit(): void {
    this.editMode = !this.editMode;
    this.successMessage = '';
    this.errorMessage = '';
    this.previewImage = null;
    this.selectedFile = null;
    
    if (!this.editMode && this.coach) {
      this.coachForm.patchValue({
        nomComplet: this.coach.nomComplet,
        email: this.coach.email,
        specialiteCoach: this.coach.specialiteCoach,
        motDePass: ''
      });
      this.originalEmail = this.coach.email;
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
    if (!this.selectedFile || !this.coach.id) return;

    this.isUploadingImage = true;
    this.errorMessage = '';

    const uploadSub = this.profileImageService.uploadProfileImage(
      this.coach.id, 
      this.selectedFile
    ).subscribe({
      next: (response) => {
        this.coach.imageUrl = response.imageUrl;
        this.coach.imagePublicId = response.user?.imagePublicId;
        
        this.isUploadingImage = false;
        this.selectedFile = null;
        this.previewImage = null;
        this.successMessage = 'Photo de profil mise à jour avec succès';
        
        const storedUser = localStorage.getItem('user');
        if (storedUser && !this.isLoggingOut) {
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
    if (this.coach) {
      event.target.src = this.getAvatarUrl(this.coach.nomComplet);
    }
  }

  handleAthleteImageError(event: any, athlete: Athlete): void {
    const imgElement = event.target as HTMLImageElement;
    if (athlete) {
      imgElement.src = this.getAvatarUrl(athlete.nomComplet);
    }
  }

  getAvatarUrl(name: string): string {
    const encodedName = encodeURIComponent(name || 'Coach');
    return `https://ui-avatars.com/api/?name=${encodedName}&size=150&background=8b5cf6&color=fff&bold=true`;
  }

  onSave(): void {
    if (this.coachForm.invalid) {
      Object.keys(this.coachForm.controls).forEach(key => {
        this.coachForm.get(key)?.markAsTouched();
      });
      return;
    }

    const newEmail = this.coachForm.get('email')?.value;
    if (!this.isValidEmail(newEmail)) {
      this.errorMessage = 'Veuillez entrer une adresse email valide';
      return;
    }

    this.isSaving = true;
    this.successMessage = '';
    this.errorMessage = '';

    const formValue = { ...this.coachForm.value };
    if (!formValue.motDePass) {
      delete formValue.motDePass;
    }

    const updateData: any = {
      nomComplet: formValue.nomComplet,
      email: formValue.email,
      role: 'COACH',
      specialiteCoach: formValue.specialiteCoach
    };

    if (formValue.motDePass) {
      updateData.motDePass = formValue.motDePass;
    }

    if (this.selectedFile) {
      const uploadSub = this.profileImageService.uploadProfileImage(this.coach.id, this.selectedFile).subscribe({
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
        this.coach = { ...this.coach, ...response.user };
        this.originalEmail = response.user.email;
        this.isSaving = false;
        this.editMode = false;
        
        const currentUser = this.authService.getCurrentUser();
        if (currentUser && currentUser.email !== response.user.email && !this.isLoggingOut) {
          this.isLoggingOut = true;
          
          this.successMessage = '✅ Email modifié avec succès ! Veuillez vous reconnecter avec votre nouvel email.';
          
          this.subscriptions.forEach(sub => sub.unsubscribe());
          this.subscriptions = [];
          
          setTimeout(() => {
            this.authService.logout();
          }, 2000);
        } else {
          this.successMessage = 'Profil mis à jour avec succès';
          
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
          this.loadAthletes();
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
        
        if (errorMessage.toLowerCase().includes('email') && 
            (errorMessage.toLowerCase().includes('déjà') || 
             errorMessage.toLowerCase().includes('already') ||
             errorMessage.toLowerCase().includes('existe'))) {
          this.errorMessage = '❌ Cet email est déjà utilisé par un autre compte. Veuillez choisir un email différent.';
          this.coachForm.patchValue({ email: this.originalEmail });
        } else {
          this.errorMessage = errorMessage;
        }
        console.error('Update error:', err);
      }
    });
    
    this.subscriptions.push(updateSub);
  }

  isFieldInvalid(fieldName: string): boolean {
    const field = this.coachForm.get(fieldName);
    return field!.invalid && (field!.dirty || field!.touched);
  }

  viewAthleteDetails(athleteId: string): void {
    console.log('View athlete details:', athleteId);
  }
}