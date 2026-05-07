import { Component, OnInit } from '@angular/core';
import { NgForm } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService, RegisterRequest, RegisterResponse } from '../services/auth.service';
import { HttpErrorResponse } from '@angular/common/http';

@Component({
  selector: 'app-signup',
  templateUrl: './signup.component.html',
  styleUrls: ['./signup.component.css'],
})
export class SignupComponent implements OnInit {
  
  // Données du formulaire
  registerData: RegisterRequest = {
    nomComplet: '',
    email: '',
    motDePass: ''
  };

  // États
  isLoading = false;
  errorMessage = '';
  successMessage = '';
  userId: string | null = null;
  registrationComplete = false;

  // Document
  selectedFile: File | null = null;
  documentUploaded = false;

  // Profile image
  selectedImage: File | null = null;
  profileImageUploaded = false;

  // Password visibility
  showPassword = false;

  // Password validation
  password = '';
  hasMinLength = false;
  hasThreeDigits = false;
  hasSpecialChar = false;
  showPasswordRequirements = false;

  constructor(
    private authService: AuthService,
    private router: Router
  ) {}

  ngOnInit(): void {
    // Vérifier s'il y a une inscription en cours
    const savedData = localStorage.getItem('pendingRegistration');
    if (savedData) {
      try {
        const parsed = JSON.parse(savedData);
        if (parsed.userId) {
          this.userId = parsed.userId;
          this.registrationComplete = true;
          this.documentUploaded = parsed.documentUploaded || false;
          this.profileImageUploaded = parsed.profileImageUploaded || false;
        }
      } catch (e) {
        console.error('Error parsing saved registration', e);
      }
    }
  }

  // Toggle password visibility
  togglePasswordVisibility(): void {
    this.showPassword = !this.showPassword;
  }

  // Password validation methods
  validatePassword(password: string): void {
    this.password = password;
    this.hasMinLength = password.length >= 12;
    this.hasThreeDigits = (password.match(/\d/g) || []).length >= 3;
    this.hasSpecialChar = /[!@#$%^&*()_+\-=\[\]{};':"\\|,.<>\/?]/.test(password);
  }

  isPasswordValid(): boolean {
    return this.hasMinLength && this.hasThreeDigits && this.hasSpecialChar;
  }

  onPasswordInput(event: Event): void {
    const inputElement = event.target as HTMLInputElement;
    this.validatePassword(inputElement.value);
    this.showPasswordRequirements = true;
    this.registerData.motDePass = inputElement.value;
  }

  onPasswordBlur(): void {
    this.showPasswordRequirements = false;
  }

  // File handling
  onFileSelected(event: Event, type: 'document' | 'image'): void {
    const inputElement = event.target as HTMLInputElement;
    const file = inputElement.files?.[0];
    
    if (!file) return;

    if (type === 'document') {
      // Check if file is PDF
      if (file.type !== 'application/pdf') {
        this.errorMessage = 'Veuillez sélectionner un fichier PDF valide';
        return;
      }
      
      // Check file size (max 10MB)
      if (file.size > 10 * 1024 * 1024) {
        this.errorMessage = 'Le fichier ne doit pas dépasser 10 Mo';
        return;
      }
      
      this.selectedFile = file;
    } else {
      // Check if file is image
      if (!file.type.startsWith('image/')) {
        this.errorMessage = 'Veuillez sélectionner une image valide';
        return;
      }
      
      // Check file size (max 5MB)
      if (file.size > 5 * 1024 * 1024) {
        this.errorMessage = 'L\'image ne doit pas dépasser 5 Mo';
        return;
      }
      
      this.selectedImage = file;
    }
    
    this.errorMessage = '';
  }

  removeFile(type: 'document' | 'image'): void {
    if (type === 'document') {
      this.selectedFile = null;
      const fileInput = document.getElementById('documentFile') as HTMLInputElement;
      if (fileInput) fileInput.value = '';
    } else {
      this.selectedImage = null;
      const fileInput = document.getElementById('profileImage') as HTMLInputElement;
      if (fileInput) fileInput.value = '';
    }
  }

  formatFileSize(bytes: number): string {
    if (bytes === 0) return '0 Bytes';
    const k = 1024;
    const sizes = ['Bytes', 'KB', 'MB'];
    const i = Math.floor(Math.log(bytes) / Math.log(k));
    return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i];
  }

  // STEP 1: Register
  onRegister(form: NgForm): void {
    // Validate form
    if (form.invalid) {
      this.errorMessage = 'Veuillez remplir tous les champs obligatoires';
      return;
    }

    // Validate password strength
    if (!this.isPasswordValid()) {
      this.errorMessage = 'Le mot de passe ne respecte pas toutes les exigences de sécurité';
      return;
    }

    this.isLoading = true;
    this.errorMessage = '';

    console.log('Registering user:', this.registerData);

    this.authService.register(this.registerData).subscribe({
      next: (response: RegisterResponse) => {
        console.log('Registration successful:', response);
        this.userId = response.userId;
        this.registrationComplete = true;
        this.successMessage = response.message;
        this.isLoading = false;

        // Sauvegarder l'état
        localStorage.setItem('pendingRegistration', JSON.stringify({
          userId: response.userId,
          email: response.email,
          documentUploaded: false,
          profileImageUploaded: false
        }));

        // REMOVED: Code verification sending
        // Les utilisateurs n'ont plus besoin de vérifier leur email
        console.log('Registration complete. User can now upload documents.');
      },
      error: (err: HttpErrorResponse) => {
        console.error('Registration error:', err);
        this.isLoading = false;
        
        if (err.status === 400) {
          this.errorMessage = err.error?.message || 'Email déjà utilisé ou données invalides';
        } else if (err.status === 0) {
          this.errorMessage = 'Impossible de se connecter au serveur';
        } else {
          this.errorMessage = 'Erreur lors de la création du compte';
        }
      }
    });
  }

  // STEP 2: Upload Document
  uploadDocument(): void {
    if (!this.userId || !this.selectedFile) {
      this.errorMessage = 'Veuillez sélectionner un fichier';
      return;
    }

    this.isLoading = true;
    this.errorMessage = '';

    this.authService.uploadDocument(this.userId, this.selectedFile).subscribe({
      next: (response) => {
        console.log('Document uploaded:', response);
        this.documentUploaded = true;
        this.isLoading = false;
        this.successMessage = 'Document téléchargé avec succès';

        // Mettre à jour l'état
        const saved = JSON.parse(localStorage.getItem('pendingRegistration') || '{}');
        saved.documentUploaded = true;
        localStorage.setItem('pendingRegistration', JSON.stringify(saved));
      },
      error: (err) => {
        console.error('Document upload error:', err);
        this.isLoading = false;
        this.errorMessage = 'Erreur lors du téléchargement du document';
      }
    });
  }

  // Upload profile image
  uploadProfileImage(): void {
    if (!this.userId || !this.selectedImage) {
      this.errorMessage = 'Veuillez sélectionner une image';
      return;
    }

    this.isLoading = true;
    this.errorMessage = '';

    this.authService.uploadProfileImage(this.userId, this.selectedImage).subscribe({
      next: (response) => {
        console.log('Profile image uploaded:', response);
        this.profileImageUploaded = true;
        this.isLoading = false;
        this.successMessage = 'Photo de profil téléchargée avec succès';

        const saved = JSON.parse(localStorage.getItem('pendingRegistration') || '{}');
        saved.profileImageUploaded = true;
        localStorage.setItem('pendingRegistration', JSON.stringify(saved));
      },
      error: (err) => {
        console.error('Profile image upload error:', err);
        this.isLoading = false;
        if (err.status === 401) {
          this.errorMessage = 'Session expirée, veuillez vous reconnecter';
        } else {
          this.errorMessage = 'Erreur lors du téléchargement de la photo';
        }
      }
    });
  }

  // Skip profile image
  skipProfileImage(): void {
    this.profileImageUploaded = true;
    const saved = JSON.parse(localStorage.getItem('pendingRegistration') || '{}');
    saved.profileImageUploaded = true;
    localStorage.setItem('pendingRegistration', JSON.stringify(saved));
    this.successMessage = 'Vous pourrez ajouter une photo plus tard';
  }

  // Finish registration
  finishRegistration(): void {
    localStorage.removeItem('pendingRegistration');
    this.router.navigate(['/login']);
  }

  // Go back to previous step
  goBack(): void {
    this.registrationComplete = false;
    this.userId = null;
  }

  // Helper method to check if form is valid
  isFormValid(form: NgForm): boolean {
    if (form.invalid) return false;
    if (!this.isPasswordValid()) return false;
    return true;
  }
}