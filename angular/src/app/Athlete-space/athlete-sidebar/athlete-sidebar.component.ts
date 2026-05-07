import { Component } from '@angular/core';
import { Router } from '@angular/router';
import { UserService } from '../../services/user.service';

@Component({
  selector: 'app-athlete-sidebar',
  templateUrl: './athlete-sidebar.component.html',
  styleUrls: ['./athlete-sidebar.component.css']
})
export class AthleteSidebarComponent {

    constructor(
    private userService: UserService,
    private router: Router
  ) {}

  logout(): void {
    this.userService.logout();
    this.router.navigate(['/login']);
  }

}
