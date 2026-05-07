import { Component } from '@angular/core';
import { Router } from '@angular/router';
import { UserService } from '../../services/user.service';


@Component({
  selector: 'app-athlete-sapce-for-coach-sidebar',
  templateUrl: './athlete-sapce-for-coach-sidebar.component.html',
  styleUrls: ['./athlete-sapce-for-coach-sidebar.component.css']
})
export class AthleteSapceForCoachSidebarComponent {

  constructor(
    private userService: UserService,
    private router: Router
  ) {}

  logout(): void {
    this.userService.logout();
    this.router.navigate(['/login']);
  }
}
