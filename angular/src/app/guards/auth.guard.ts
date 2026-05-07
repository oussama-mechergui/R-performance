import { Injectable } from '@angular/core';
import { Router, CanActivate, ActivatedRouteSnapshot, RouterStateSnapshot } from '@angular/router';
import { AuthService } from '../services/auth.service';

@Injectable({
  providedIn: 'root'
})
export class AuthGuard implements CanActivate {
  
  constructor(
    private router: Router,
    private authService: AuthService
  ) {}

  canActivate(route: ActivatedRouteSnapshot, state: RouterStateSnapshot) {
    const currentUser = this.authService.getCurrentUser();
    
    // Permettre l'accès à la page login sans restriction
    if (state.url === '/login') {
      return true;
    }
    
    if (currentUser && currentUser.token) {
      if (!currentUser.verifie) {
        const pendingUser = localStorage.getItem('pendingUser');
        if (pendingUser) {
          this.router.navigate(['/verify-account']);
          return false;
        } else {
          this.authService.logout();
          this.router.navigate(['/login']);
          return false;
        }
      }
      
      if (route.data['roles'] && !route.data['roles'].includes(currentUser.role)) {
        this.authService.logout();
        this.router.navigate(['/login']);
        return false;
      }
      
      if (!currentUser.active) {
        this.authService.logout();
        this.router.navigate(['/login'], { 
          queryParams: { 
            returnUrl: state.url,
            message: 'Votre compte est désactivé'
          } 
        });
        return false;
      }
      
      return true;
    }

    this.router.navigate(['/login'], { queryParams: { returnUrl: state.url } });
    return false;
  }
}