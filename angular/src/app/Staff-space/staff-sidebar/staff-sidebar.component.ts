import { Component } from '@angular/core';
import { Router } from '@angular/router';
import { UserService } from '../../services/user.service';

@Component({
  selector: 'app-staff-sidebar',
  templateUrl: './staff-sidebar.component.html',
  styleUrls: ['./staff-sidebar.component.css']
})
export class StaffSidebarComponent {
        constructor(
      private userService: UserService,
      private router: Router
    ) {}
  
    logout(): void {
      this.userService.logout();
      this.router.navigate(['/login']);
    }
}
