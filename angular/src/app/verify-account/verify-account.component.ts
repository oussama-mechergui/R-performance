import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../services/auth.service';

interface PendingUser {
  email: string;
  motDePass: string;
  id?: string;
  nomComplet?: string;
  role?: string;
  token?: string;
  [key: string]: any;
}

@Component({
  selector: 'app-verify-account',
  templateUrl: './verify-account.component.html',
  styleUrls: ['./verify-account.component.css']
})
export class VerifyAccountComponent implements OnInit {

  code = '';
  error = '';
  isLoading = false;
  email: string = '';
  successMessage = '';

  constructor(
    private router: Router, 
    private authService: AuthService
  ) {}

  ngOnInit() {
    console.log('VerifyAccountComponent initialized');
    
    const currentUser = this.authService.getCurrentUser();
    if (currentUser && currentUser.verifie) {
      console.log('User already verified, redirecting to dashboard');
      this.authService.redirectBasedOnRole(currentUser);
      return;
    }
    
    const pendingUser = localStorage.getItem('pendingUser');
    
    if (pendingUser) {
      try {
        const user: PendingUser = JSON.parse(pendingUser);
        this.email = user.email;
        console.log('Verifying account for email:', this.email);
      } catch (e) {
        console.error('Error parsing pendingUser:', e);
        this.error = 'Erreur de données utilisateur';
        setTimeout(() => {
          this.authService.logout();
          this.router.navigate(['/login']);
        }, 2000);
      }
    } else {
      console.log('No pending user found');
      this.error = 'Session expirée';
      setTimeout(() => {
        this.authService.logout();
        this.router.navigate(['/login']);
      }, 2000);
    }
  }

  onSubmit() {
    const pendingUser = localStorage.getItem('pendingUser');

    if (!pendingUser) {
      this.error = 'Session expirée';
      this.authService.logout();
      this.router.navigate(['/login']);
      return;
    }

    let user: PendingUser;
    try {
      user = JSON.parse(pendingUser);
    } catch (e) {
      this.error = 'Erreur de données';
      return;
    }

    if (!this.code) {
      this.error = 'Veuillez entrer le code de vérification';
      return;
    }

    this.isLoading = true;
    this.error = '';

    console.log('Verifying code for email:', user.email, 'Code:', this.code);

    this.authService.verifyCode(user.email, this.code).subscribe({
      next: (updatedUser: any) => {
        console.log('Verification successful:', updatedUser);
        
        localStorage.removeItem('pendingUser');
        localStorage.removeItem('verificationEmail');
        
        this.isLoading = false;
        this.successMessage = 'Compte vérifié avec succès! Vous pouvez maintenant vous connecter.';
        
        setTimeout(() => {
          this.authService.logout();
          this.router.navigate(['/login']);
        }, 2000);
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