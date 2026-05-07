import { Component, OnInit, HostListener, AfterViewInit } from '@angular/core';
import { Router } from '@angular/router';
import { UserService } from '../services/user.service';

@Component({
  selector: 'app-home',
  templateUrl: './home.component.html',
  styleUrls: ['./home.component.css']
})
export class HomeComponent implements OnInit, AfterViewInit {
  isScrolled = false;
  isMobileMenuOpen = false;

  // Statistics
  totalUsers = 0;
  totalAthletes = 0;
  totalCoaches = 0;
  totalStaff = 0;

  // Animated statistics
  animatedStats = {
    totalUsers: 0,
    totalAthletes: 0,
    totalCoaches: 0,
    totalStaff: 0
  };

  // Loading state
  isLoadingStats = true;

  constructor(
    private userService: UserService,
    private router: Router
  ) {}

  ngOnInit() {
    this.loadPublicStats();
  }

  ngAfterViewInit() {
    setTimeout(() => this.observeElements(), 500);
  }

  @HostListener('window:scroll')
  onWindowScroll() {
    this.isScrolled = window.scrollY > 50;
  }

  loadPublicStats() {
    this.isLoadingStats = true;
    
    // Use the public stats endpoint (no authentication required)
    this.userService.getPublicStats().subscribe({
      next: (stats) => {
        console.log('Public stats loaded:', stats);
        
        this.totalAthletes = stats.totalAthletes || 0;
        this.totalCoaches = stats.totalCoaches || 0;
        this.totalStaff = stats.totalStaff || 0;
        this.totalUsers = stats.totalUsers || 0;
        
        this.animateNumbers();
        this.isLoadingStats = false;
      },
      error: (err) => {
        console.error('Error loading public stats:', err);
        // Fallback to demo data if API fails
        this.loadDemoData();
        this.isLoadingStats = false;
      }
    });
  }

  loadDemoData() {
    // Demo data for presentation if API fails
    this.totalAthletes = 150;
    this.totalCoaches = 25;
    this.totalStaff = 18;
    this.totalUsers = 193;
    this.animateNumbers();
  }

  animateNumbers() {
    const duration = 2000;
    const steps = 60;
    const interval = duration / steps;

    const incrementUsers = this.totalUsers / steps;
    const incrementAthletes = this.totalAthletes / steps;
    const incrementCoaches = this.totalCoaches / steps;
    const incrementStaff = this.totalStaff / steps;

    let currentStep = 0;

    const timer = setInterval(() => {
      currentStep++;

      this.animatedStats.totalUsers = Math.min(
        Math.round(incrementUsers * currentStep),
        this.totalUsers
      );
      
      this.animatedStats.totalAthletes = Math.min(
        Math.round(incrementAthletes * currentStep),
        this.totalAthletes
      );
      
      this.animatedStats.totalCoaches = Math.min(
        Math.round(incrementCoaches * currentStep),
        this.totalCoaches
      );
      
      this.animatedStats.totalStaff = Math.min(
        Math.round(incrementStaff * currentStep),
        this.totalStaff
      );

      if (currentStep >= steps) {
        clearInterval(timer);
        this.animatedStats = {
          totalUsers: this.totalUsers,
          totalAthletes: this.totalAthletes,
          totalCoaches: this.totalCoaches,
          totalStaff: this.totalStaff
        };
      }
    }, interval);
  }

  scrollToSection(sectionId: string, event: Event) {
    event.preventDefault();
    const element = document.getElementById(sectionId);
    if (element) {
      const yOffset = -80;
      const y = element.getBoundingClientRect().top + window.pageYOffset + yOffset;
      window.scrollTo({ top: y, behavior: 'smooth' });
      this.isMobileMenuOpen = false;
    }
  }

  toggleMobileMenu() {
    this.isMobileMenuOpen = !this.isMobileMenuOpen;
  }

  observeElements() {
    const observer = new IntersectionObserver(
      (entries) => {
        entries.forEach(entry => {
          if (entry.isIntersecting) {
            entry.target.classList.add('visible');
          }
        });
      },
      { threshold: 0.1, rootMargin: '0px 0px -50px 0px' }
    );

    document.querySelectorAll('.animate-on-scroll').forEach(el => {
      observer.observe(el);
    });
  }
}