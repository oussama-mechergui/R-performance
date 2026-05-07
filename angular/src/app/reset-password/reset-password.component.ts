import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';  // Changé de UserService à AuthService

@Component({
  selector: 'app-reset-password',
  templateUrl: './reset-password.component.html',
  styleUrls: ['./reset-password.component.css']
})
export class ResetPasswordComponent implements OnInit {
  token: string = '';
  newPassword: string = '';
  confirmPassword: string = '';
  error: string = '';
  successMessage: string = '';

  submitted = false;
  
  // Password visibility toggles
  showNewPassword: boolean = false;
  showConfirmPassword: boolean = false;
  
  // Password validation properties
  hasMinLength = false;
  hasThreeDigits = false;
  hasSpecialChar = false;
  showPasswordRequirements = false;
  showConfirmPasswordRequirements = false;

  constructor(
    private route: ActivatedRoute,
    private authService: AuthService,  // Changé de UserService à AuthService
    private router: Router
  ) {}

  ngOnInit() {
    this.token = this.route.snapshot.queryParams['token'];
    if (!this.token) {
      this.error = 'Lien invalide';
    }
  }

  // Toggle password visibility
  toggleNewPasswordVisibility(): void {
    this.showNewPassword = !this.showNewPassword;
  }

  toggleConfirmPasswordVisibility(): void {
    this.showConfirmPassword = !this.showConfirmPassword;
  }

  // Password validation methods
  validatePassword(password: string): void {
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

  onConfirmPasswordInput(event: Event): void {
    const inputElement = event.target as HTMLInputElement;
    this.showConfirmPasswordRequirements = true;
  }

  onConfirmPasswordBlur(): void {
    this.showConfirmPasswordRequirements = false;
  }

  doPasswordsMatch(): boolean {
    return this.newPassword === this.confirmPassword;
  }

  onSubmit() {
    this.submitted = true;
    this.error = '';
    this.successMessage = '';

    // Validation des champs
    if (!this.newPassword || !this.confirmPassword) {
      this.error = 'Tous les champs sont requis';
      return;
    }

    // Validation du mot de passe avec les critères
    if (!this.isPasswordValid()) {
      this.error = 'Le mot de passe ne respecte pas toutes les exigences de sécurité';
      return;
    }

    // Vérification de la correspondance
    if (!this.doPasswordsMatch()) {
      this.error = 'Les mots de passe ne correspondent pas';
      return;
    }

    if (!this.token) {
      this.error = 'Token invalide';
      return;
    }

    // Utiliser AuthService avec le bon endpoint /users/reset-password
    this.authService.resetPassword(this.token, this.newPassword).subscribe({
      next: () => {
        this.successMessage = 'Mot de passe modifié avec succès !';
        setTimeout(() => this.router.navigate(['/login']), 3000);
      },
      error: (err) => {
        console.error('Reset password error:', err);
        this.error = err.error?.message || 'Erreur lors de la réinitialisation';
      }
    });
  }
}