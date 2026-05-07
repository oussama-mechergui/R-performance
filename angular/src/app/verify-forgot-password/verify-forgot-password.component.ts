import { Component } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../services/auth.service';  // Changé de UserService à AuthService

@Component({
  selector: 'app-verify-forgot-password',
  templateUrl: './verify-forgot-password.component.html',
  styleUrls: ['./verify-forgot-password.component.css']
})
export class VerifyForgotPasswordComponent {

  code = '';
  error = '';
  isLoading = false;

  constructor(
    private authService: AuthService,  // Changé de UserService à AuthService
    private router: Router
  ) {}

  onSubmit() {
    const email = localStorage.getItem('verificationEmail');

    if (!email) {
      this.error = 'Session expirée';
      return;
    }

    if (!this.code) {
      this.error = 'Veuillez entrer le code de vérification';
      return;
    }

    this.isLoading = true;
    this.error = '';

    // Utiliser AuthService avec le bon endpoint /users/verify
    this.authService.verifyCode(email, this.code).subscribe({
      next: () => {
        this.isLoading = false;
        console.log('Code verified successfully');
        this.router.navigate(['/reset-password']);
      },
      error: (err) => {
        this.isLoading = false;
        console.error('Verification error:', err);
        
        if (err.status === 0) {
          this.error = 'Impossible de se connecter au serveur';
        } else if (err.status === 400) {
          this.error = err.error?.message || 'Code incorrect';
        } else {
          this.error = err.error?.message || 'Erreur de vérification';
        }
      }
    });
  }
}