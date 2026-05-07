import { Component } from '@angular/core';
import { Router } from '@angular/router';
import { UserService } from '../../services/user.service';

@Component({
  selector: 'app-coach-sidebar',
  templateUrl: './coach-sidebar.component.html',
  styleUrls: ['./coach-sidebar.component.css']
})
export class CoachSidebarComponent {


      constructor(
      private userService: UserService,
      private router: Router
    ) {}
  
    logout(): void {
      this.userService.logout();
      this.router.navigate(['/login']);
    }
}
