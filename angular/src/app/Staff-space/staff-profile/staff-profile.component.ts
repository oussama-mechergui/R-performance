import { Component, OnInit, ElementRef, ViewChild, OnDestroy } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { AuthService } from '../../services/auth.service';
import { UserService } from '../../services/user.service';
import { ProfileService, UserProfile } from '../../services/profile.service';
import { ProfileImageService } from '../../services/ProfileImageService';
import { Subscription } from 'rxjs';

@Component({
  selector: 'app-staff-profile',
  templateUrl: './staff-profile.component.html',
  styleUrls: ['./staff-profile.component.css']
})
export class StaffProfileComponent implements OnInit, OnDestroy {
  @ViewChild('fileInput') fileInput!: ElementRef;

  staff!: UserProfile;
  editMode = false;
  staffForm!: FormGroup;
  isLoading = true;
  isSaving = false;
  isUploadingImage = false;
  successMessage = '';
  errorMessage = '';
  previewImage: string | null = null;
  selectedFile: File | null = null;
  originalEmail: string = '';
  isLoggingOut: boolean = false;
  
  // Statistics
  totalConseils: number = 0;
  lastConnectionDate: Date = new Date();
  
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
    this.getLastConnectionFromToken();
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

    console.log('Fetching staff profile for ID:', currentUser.id);

    const profileSub = this.profileService.getMyProfile().subscribe({
      next: (data: UserProfile) => {
        if (this.isLoggingOut) return;
        console.log('Staff profile data received:', data);
        this.staff = data;
        this.originalEmail = data.email;
        this.initForm();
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

  getLastConnectionFromToken(): void {
    const token = this.authService.getToken();
    if (token) {
      try {
        const base64Url = token.split('.')[1];
        const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/');
        const payload = JSON.parse(window.atob(base64));
        
        if (payload.iat) {
          this.lastConnectionDate = new Date(payload.iat * 1000);
        } else {
          this.lastConnectionDate = new Date();
        }
      } catch (e) {
        console.error('Error decoding token', e);
        this.lastConnectionDate = new Date();
      }
    }
  }

  initForm(): void {
    this.staffForm = this.fb.group({
      nomComplet: [this.staff.nomComplet, Validators.required],
      email: [this.staff.email, [Validators.required, Validators.email]],
      specialiteStaff: [this.staff.specialiteStaff || '', Validators.required],
      motDePass: ['', [Validators.minLength(6)]]
    });
  }

  toggleEdit(): void {
    this.editMode = !this.editMode;
    this.successMessage = '';
    this.errorMessage = '';
    this.previewImage = null;
    this.selectedFile = null;
    
    if (!this.editMode && this.staff) {
      this.staffForm.patchValue({
        nomComplet: this.staff.nomComplet,
        email: this.staff.email,
        specialiteStaff: this.staff.specialiteStaff,
        motDePass: ''
      });
      this.originalEmail = this.staff.email;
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
    if (!this.selectedFile || !this.staff.id) return;

    this.isUploadingImage = true;
    this.errorMessage = '';

    const uploadSub = this.profileImageService.uploadProfileImage(
      this.staff.id, 
      this.selectedFile
    ).subscribe({
      next: (response) => {
        this.staff.imageUrl = response.imageUrl;
        this.staff.imagePublicId = response.user?.imagePublicId;
        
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
    if (this.staff) {
      event.target.src = this.getAvatarUrl(this.staff.nomComplet);
    }
  }

  getAvatarUrl(name: string): string {
    const encodedName = encodeURIComponent(name || 'Staff Medical');
    return `https://ui-avatars.com/api/?name=${encodedName}&size=150&background=ec4899&color=fff&bold=true`;
  }

  onSave(): void {
    if (this.staffForm.invalid) {
      Object.keys(this.staffForm.controls).forEach(key => {
        this.staffForm.get(key)?.markAsTouched();
      });
      return;
    }

    const newEmail = this.staffForm.get('email')?.value;
    if (!this.isValidEmail(newEmail)) {
      this.errorMessage = 'Veuillez entrer une adresse email valide';
      return;
    }

    this.isSaving = true;
    this.successMessage = '';
    this.errorMessage = '';

    const formValue = { ...this.staffForm.value };
    if (!formValue.motDePass) {
      delete formValue.motDePass;
    }

    const updateData: any = {
      nomComplet: formValue.nomComplet,
      email: formValue.email,
      role: 'STAFF',
      specialiteStaff: formValue.specialiteStaff
    };

    if (formValue.motDePass) {
      updateData.motDePass = formValue.motDePass;
    }

    if (this.selectedFile) {
      const uploadSub = this.profileImageService.uploadProfileImage(this.staff.id, this.selectedFile).subscribe({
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
        this.staff = { ...this.staff, ...response.user };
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
          this.staffForm.patchValue({ email: this.originalEmail });
        } else {
          this.errorMessage = errorMessage;
        }
        console.error('Update error:', err);
      }
    });
    
    this.subscriptions.push(updateSub);
  }

  isFieldInvalid(fieldName: string): boolean {
    const field = this.staffForm.get(fieldName);
    return field!.invalid && (field!.dirty || field!.touched);
  }
}