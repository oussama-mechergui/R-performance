import { NgModule } from '@angular/core';
import { BrowserModule } from '@angular/platform-browser';
import { FormsModule, ReactiveFormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { HTTP_INTERCEPTORS, HttpClientModule } from '@angular/common/http';

import { AppRoutingModule } from './app-routing.module';
import { AppComponent } from './app.component';



// AUTH
import { LoginComponent } from './login/login.component';
import { SignupComponent } from './signup/signup.component';

// VERIFY / PASSWORD
import { VerifyAccountComponent } from './verify-account/verify-account.component';
import { VerifyForgotPasswordComponent } from './verify-forgot-password/verify-forgot-password.component';
import { ResetPasswordComponent } from './reset-password/reset-password.component';

// ADMIN
import { AdminLayoutComponent } from './Admin-space/admin-layout/admin-layout.component';
import { AdminProfileComponent } from './Admin-space/admin-profile/admin-profile.component';
import { GestionUserComponent } from './Admin-space/gestion-user/gestion-user.component';

// PROFILES
import { CoachProfileComponent } from './Coach-space/coach-profile/coach-profile.component';
import { AthleteProfileComponent } from './Athlete-space/athlete-profile/athlete-profile.component';
import { StaffProfileComponent } from './Staff-space/staff-profile/staff-profile.component';

// SHARED
import { SidebarComponent } from './Admin-space/sidebar/sidebar.component';

// INTERCEPTORS
import { AuthInterceptor } from './interceptors/auth.interceptor';
import { AthleteLayoutComponent } from './Athlete-space/athlete-layout/athlete-layout.component';
import { AthleteSidebarComponent } from './Athlete-space/athlete-sidebar/athlete-sidebar.component';
import { CoachLayoutComponent } from './Coach-space/coach-layout/coach-layout.component';
import { CoachSidebarComponent } from './Coach-space/coach-sidebar/coach-sidebar.component';
import { StaffLayoutComponent } from './Staff-space/staff-layout/staff-layout.component';
import { StaffSidebarComponent } from './Staff-space/staff-sidebar/staff-sidebar.component';
import { AthleteTableComponent } from './Coach-space/athlete-table/athlete-table.component';
import { GestionSeanceComponent } from './athlete-sapce-forCoach/gestion-seance/gestion-seance.component';
import { AthleteSapceForCoachLayoutComponent } from './athlete-sapce-forCoach/athlete-sapce-for-coach-layout/athlete-sapce-for-coach-layout.component';
import { AthleteSapceForCoachSidebarComponent } from './athlete-sapce-forCoach/athlete-sapce-for-coach-sidebar/athlete-sapce-for-coach-sidebar.component';
import { SeancesComponent } from './Athlete-space/seances/seances.component';
import { HomeComponent } from './home/home.component';
import { CoachUploadComponent } from './Coach-space/coach-upload/coach-upload.component';
import { AthleteDashboardComponent } from './athlete-sapce-forCoach/athlete-dashboard/athlete-dashboard.component';
import { RapportComponent } from './athlete-sapce-forCoach/rapport/rapport.component';
import { FrenchDatePipe } from './pipes/french-date.pipe'; 
import { AuthService } from './services/auth.service';
import { AuthGuard } from './guards/auth.guard';
import { ProfileService } from './services/profile.service';
import { EmailService } from './services/email.service';
import { ConseilsAthleteComponent } from './Athlete-space/conseils-athlete/conseils-athlete.component';
import { StaffAthletesByCoachComponent } from './Staff-space/staff-athletes-by-coach/staff-athletes-by-coach.component';
import { EspaceAthleteForStaffComponent } from './Staff-space/espace-athlete-for-staff/espace-athlete-for-staff.component';

@NgModule({
  declarations: [
    AppComponent,
    LoginComponent,
    SignupComponent,
    VerifyAccountComponent,
    VerifyForgotPasswordComponent,
    ResetPasswordComponent,
    AdminLayoutComponent,
    AdminProfileComponent,
    GestionUserComponent,
    CoachProfileComponent,
    AthleteProfileComponent,
    StaffProfileComponent,
    SidebarComponent,
    AthleteLayoutComponent,
    AthleteSidebarComponent,
    CoachLayoutComponent,
    CoachSidebarComponent,
    StaffLayoutComponent,
    StaffSidebarComponent,
    AthleteTableComponent,
    GestionSeanceComponent,
    AthleteSapceForCoachLayoutComponent,
    AthleteSapceForCoachSidebarComponent,
    SeancesComponent,
    HomeComponent,
    CoachUploadComponent,
    AthleteDashboardComponent,
    RapportComponent,
    FrenchDatePipe,
    ConseilsAthleteComponent,
    StaffAthletesByCoachComponent,
    EspaceAthleteForStaffComponent
    
  ],
  imports: [
    BrowserModule,
    AppRoutingModule,
    RouterModule,
    FormsModule,
    HttpClientModule,
    ReactiveFormsModule
  ],
  providers: [
    AuthService,  // <-- IMPORTANT: AuthService doit être ici
    AuthGuard,
    ProfileService,
    EmailService,
    {
      provide: HTTP_INTERCEPTORS,
      useClass: AuthInterceptor,
      multi: true
    }
  ],
  bootstrap: [AppComponent]
})
export class AppModule { }