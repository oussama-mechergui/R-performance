import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService, AuthResponse } from '../services/auth.service';

@Component({
  selector: 'app-login',
  templateUrl: './login.component.html',
  styleUrls: ['./login.component.css']
})
export class LoginComponent implements OnInit {

  loginForm!: FormGroup;
  forgotForm!: FormGroup;

  submitted = false;
  isLoading = false;
  showPassword = false;
  errorMessage = '';
  forgotSuccessMessage = '';

  // Password validation properties
  password = '';
  hasMinLength = false;
  hasThreeDigits = false;
  hasSpecialChar = false;
  showPasswordRequirements = false;

  // Modal
  showForgotModal = false;
  modalErrorMessage = '';
  modalIsLoading = false;

  constructor(
    private fb: FormBuilder,
    private authService: AuthService,
    private router: Router
  ) {}

  ngOnInit(): void {
    localStorage.removeItem('pendingUser');
    localStorage.removeItem('verificationEmail');
    
    if (this.authService.isLoggedIn()) {
      const user = this.authService.getCurrentUser();
      if (user) {
        this.authService.redirectBasedOnRole(user);
      }
    }

    this.loginForm = this.fb.group({
      email: ['', [Validators.required, Validators.email]],
      password: ['', [Validators.required]]
    });

    this.forgotForm = this.fb.group({
      email: ['', [Validators.required, Validators.email]]
    });
  }

  get f() {
    return this.loginForm.controls;
  }

  get ff() {
    return this.forgotForm.controls;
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
  }

  onPasswordBlur(): void {
    this.showPasswordRequirements = false;
  }

  // ================= LOGIN =================
  onSubmit() {
    this.submitted = true;
    this.errorMessage = '';

    if (this.loginForm.invalid) {
      console.log('Form invalid');
      return;
    }

    // Get raw values - DO NOT MODIFY
    let email = this.loginForm.get('email')?.value;
    let password = this.loginForm.get('password')?.value;
    
    console.log('Raw email:', email);
    console.log('Raw password:', password);
    console.log('Raw password length:', password?.length);
    console.log('Password characters:', password?.split('').join(','));
    
    // Only trim email, NEVER trim password
    email = email ? email.trim().toLowerCase() : '';
    
    // Validate password requirements (keep your validator)
    this.validatePassword(password);
    if (!this.isPasswordValid()) {
      this.errorMessage = 'Le mot de passe doit contenir au moins 12 caractères, 3 chiffres et 1 caractère spécial';
      return;
    }

    this.isLoading = true;

    this.authService.login(email, password).subscribe({
      next: (response: AuthResponse) => {
        console.log('Login success:', response.email);
        this.isLoading = false;

        if (!response.verifie) {
          this.isLoading = true;
          this.authService.handlePendingVerification(response, password);
          return;
        }

        if (!response.active) {
          this.errorMessage = 'Votre compte est désactivé. Veuillez contacter l\'administrateur.';
          return;
        }

        this.authService.redirectBasedOnRole(response);
      },
      error: (err) => {
        console.error('Login error:', err);
        
        // If invalid password, try to fix it automatically
        if (err.status === 401 && err.error?.message === 'Invalid password') {
          console.log('Attempting to fix password for:', email);
          
          // Call fix endpoint
          this.authService.fixUserPassword(email, password).subscribe({
            next: (fixResponse) => {
              console.log('Password fixed, retrying login...', fixResponse);
              // Retry login with same credentials
              this.authService.login(email, password).subscribe({
                next: (retryResponse) => {
                  console.log('Login successful after password fix:', retryResponse.email);
                  this.isLoading = false;
                  
                  if (!retryResponse.verifie) {
                    this.authService.handlePendingVerification(retryResponse, password);
                    return;
                  }
                  
                  if (!retryResponse.active) {
                    this.errorMessage = 'Votre compte est désactivé. Veuillez contacter l\'administrateur.';
                    return;
                  }
                  
                  this.authService.redirectBasedOnRole(retryResponse);
                },
                error: (retryErr) => {
                  console.error('Login still failing after password fix:', retryErr);
                  this.isLoading = false;
                  this.errorMessage = 'Email ou mot de passe incorrect';
                }
              });
            },
            error: (fixErr) => {
              console.error('Failed to fix password:', fixErr);
              this.isLoading = false;
              this.errorMessage = err.error?.message || 'Email ou mot de passe incorrect';
            }
          });
        } else {
          this.isLoading = false;
          if (err.status === 401) {
            this.errorMessage = err.error?.message || 'Email ou mot de passe incorrect';
          } else if (err.status === 0) {
            this.errorMessage = 'Impossible de se connecter au serveur';
          } else {
            this.errorMessage = err.error?.message || 'Une erreur est survenue';
          }
        }
      }
    });
  }

  togglePasswordVisibility() {
    this.showPassword = !this.showPassword;
  }

  // ================= MODAL =================

  openForgotModal() {
    this.showForgotModal = true;
    this.modalErrorMessage = '';
    this.forgotForm.reset();
  }

  closeForgotModal() {
    this.showForgotModal = false;
    this.modalErrorMessage = '';
    this.modalIsLoading = false;
    this.forgotForm.reset();
  }

  confirmForgotPassword() {
    this.forgotForm.markAllAsTouched();

    if (this.forgotForm.invalid) return;

    this.modalIsLoading = true;
    this.modalErrorMessage = '';

    let email = this.forgotForm.value.email.trim().toLowerCase();

    this.authService.forgotPassword(email).subscribe({
      next: () => {
        this.modalIsLoading = false;
        this.forgotSuccessMessage = 'Un lien de réinitialisation a été envoyé à votre email';
        this.closeForgotModal();

        setTimeout(() => {
          this.forgotSuccessMessage = '';
        }, 5000);
      },
      error: (err) => {
        this.modalIsLoading = false;
        if (err.status === 404) {
          this.modalErrorMessage = 'Aucun compte trouvé avec cet email';
        } else {
          this.modalErrorMessage = err.error?.message || 'Email introuvable';
        }
      }
    });
  }
}