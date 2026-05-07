import { Injectable } from '@angular/core';
import { HttpInterceptor, HttpRequest, HttpHandler, HttpEvent, HttpErrorResponse } from '@angular/common/http';
import { Observable, throwError } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { AuthService } from '../services/auth.service';

@Injectable()
export class AuthInterceptor implements HttpInterceptor {
  
  constructor(
    private authService: AuthService
  ) {}

  intercept(req: HttpRequest<any>, next: HttpHandler): Observable<HttpEvent<any>> {
    const token = this.authService.getToken();
    
    // Ne pas ajouter de token pour les endpoints publics
    const publicEndpoints = [
      '/users/register',
      '/users/send-verification',
      '/users/verify',
      '/users/forgot-password',
      '/users/reset-password',
      '/auth/login',
      '/documents/upload',
      '/profile-image/upload'
    ];
    
    const isPublicEndpoint = publicEndpoints.some(endpoint => req.url.includes(endpoint));
    
    if (token && !isPublicEndpoint) {
      req = req.clone({
        setHeaders: {
          Authorization: `Bearer ${token}`
        }
      });
    }

    return next.handle(req).pipe(
      catchError((error: HttpErrorResponse) => {
        if (error.status === 401 && !isPublicEndpoint) {
          // Auto logout if 401 response returned from api
          this.authService.logout();
        }
        return throwError(error);
      })
    );
  }
}