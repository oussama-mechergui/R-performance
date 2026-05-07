import { NgModule } from '@angular/core';
import { RouterModule, Routes } from '@angular/router';

import { LoginComponent } from './login/login.component';
import { SignupComponent } from './signup/signup.component';
import { HomeComponent } from './home/home.component'; // Import HomeComponent

// ===== PROFILE COMPONENTS =====
import { AdminProfileComponent } from './Admin-space/admin-profile/admin-profile.component';
import { CoachProfileComponent } from './Coach-space/coach-profile/coach-profile.component';
import { AthleteProfileComponent } from './Athlete-space/athlete-profile/athlete-profile.component';
import { StaffProfileComponent } from './Staff-space/staff-profile/staff-profile.component';
import { GestionUserComponent } from './Admin-space/gestion-user/gestion-user.component';
import { VerifyAccountComponent } from './verify-account/verify-account.component';
import { AdminLayoutComponent } from './Admin-space/admin-layout/admin-layout.component';
import { VerifyForgotPasswordComponent } from './verify-forgot-password/verify-forgot-password.component';
import { ResetPasswordComponent } from './reset-password/reset-password.component';
import { AthleteLayoutComponent } from './Athlete-space/athlete-layout/athlete-layout.component';
import { CoachLayoutComponent } from './Coach-space/coach-layout/coach-layout.component';
import { StaffLayoutComponent } from './Staff-space/staff-layout/staff-layout.component';

// ===== GUARDS =====
import { AuthGuard } from './guards/auth.guard';
import { AthleteSapceForCoachLayoutComponent } from './athlete-sapce-forCoach/athlete-sapce-for-coach-layout/athlete-sapce-for-coach-layout.component';
import { AthleteTableComponent } from './Coach-space/athlete-table/athlete-table.component';
import { GestionSeanceComponent } from './athlete-sapce-forCoach/gestion-seance/gestion-seance.component';
import { SeancesComponent } from './Athlete-space/seances/seances.component';
import { CoachUploadComponent } from './Coach-space/coach-upload/coach-upload.component';
import { AthleteDashboardComponent } from './athlete-sapce-forCoach/athlete-dashboard/athlete-dashboard.component';
import { RapportComponent } from './athlete-sapce-forCoach/rapport/rapport.component';
import { ConseilsAthleteComponent } from './Athlete-space/conseils-athlete/conseils-athlete.component';
import { StaffAthletesByCoachComponent } from './Staff-space/staff-athletes-by-coach/staff-athletes-by-coach.component';
import { EspaceAthleteForStaffComponent } from './Staff-space/espace-athlete-for-staff/espace-athlete-for-staff.component';

const routes: Routes = [
  { path: '', redirectTo: 'home', pathMatch: 'full' }, // Changed from 'login' to 'home'

  // PUBLIC PAGES
  { path: 'home', component: HomeComponent }, // New home route
  
  // AUTH (public)
  { path: 'login', component: LoginComponent },
  { path: 'signup', component: SignupComponent },
  { path: 'verify-account', component: VerifyAccountComponent },
  { path: 'verify-forgot-password', component: VerifyForgotPasswordComponent },
  { path: 'reset-password', component: ResetPasswordComponent },

  // ===== COACH SPACE =====
  {
    path: 'coach',
    component: CoachLayoutComponent,
    canActivate: [AuthGuard],
    data: { roles: ['COACH'] },
    children: [
      { path: 'coach-profile', component: CoachProfileComponent },
      { path: 'athlete-table', component: AthleteTableComponent },
      { path: 'coach-upload' , component:CoachUploadComponent},
      { path: '', redirectTo: 'coach-profile', pathMatch: 'full' }
    ]
  },

  // ===== ATHLETE SPACE FOR COACH =====
  {
    path: 'athlete-sapce-forCoach/:id',
    component: AthleteSapceForCoachLayoutComponent,
    canActivate: [AuthGuard],
    data: { roles: ['COACH'] },
    children: [
      { path: '', redirectTo: 'athlete-dashboard', pathMatch: 'full' },
      { path: 'gestion-seance', component: GestionSeanceComponent },
      { path: 'athlete-dashboard', component:AthleteDashboardComponent},
      { path: 'rapport',component:RapportComponent}
    ]
  },

  // ===== ATHLETE SPACE =====
  {
    path: 'athlete',
    component: AthleteLayoutComponent,
    canActivate: [AuthGuard],
    data: { roles: ['ATHLETE'] },
    children: [
      { path: 'athlete-profile', component: AthleteProfileComponent },
      { path: 'seances' , component: SeancesComponent},
      { path: 'conseils-athlete' , component:ConseilsAthleteComponent},
      { path: '', redirectTo: 'athlete-profile', pathMatch: 'full' }
    ]
  },

  // ===== STAFF SPACE =====
  {
    path: 'staff',
    component: StaffLayoutComponent,
    canActivate: [AuthGuard],
    data: { roles: ['STAFF'] },
    children: [
      { path: 'staff-profile', component: StaffProfileComponent },
      { path: 'staff-athletes-by-coach', component:StaffAthletesByCoachComponent},
      { path: 'espace-athlete-for-staff/:id', component: EspaceAthleteForStaffComponent },
      { path: '', redirectTo: 'staff-profile', pathMatch: 'full' }
    ]
  },

  // ===== ADMIN SPACE =====
  {
    path: 'admin',
    component: AdminLayoutComponent,
    canActivate: [AuthGuard],
    data: { roles: ['ADMIN'] },
    children: [
      { path: 'admin-profile', component: AdminProfileComponent },
      { path: 'gestion-user', component: GestionUserComponent },
      { path: '', redirectTo: 'admin-profile', pathMatch: 'full' }
    ]
  },

  // FALLBACK
  { path: '**', redirectTo: 'home' } // Changed from 'login' to 'home'
];

@NgModule({
  imports: [RouterModule.forRoot(routes)],
  exports: [RouterModule]
})
export class AppRoutingModule { }