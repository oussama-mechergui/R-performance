import { Component, ChangeDetectorRef, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { UserService } from '../../services/user.service';
import { AiService } from '../../services/ai.service';
import { AnalyseResponse } from '../../models/athlete-dashboard.model';
import { DomSanitizer, SafeUrl } from '@angular/platform-browser';

@Component({
  selector: 'app-coach-upload',
  templateUrl: './coach-upload.component.html',
  styleUrls: ['./coach-upload.component.css']
})
export class CoachUploadComponent implements OnInit {
  uploadForm: FormGroup;
  selectedFile: File | null = null;
  isDragover = false;
  
  processing = false;
  uploadProgress = 0;
  errorMessage = '';
  successMessage = '';
  
  result: AnalyseResponse | null = null;
  graphiques: { nom: string, url: SafeUrl }[] = [];
  
  currentCoachId = '';
  isInitialized = false;

  constructor(
    private fb: FormBuilder,
    private userService: UserService,
    private aiService: AiService,
    private router: Router,
    private sanitizer: DomSanitizer,
    private cdr: ChangeDetectorRef
  ) {
    this.uploadForm = this.fb.group({
      file: [null, Validators.required],
      saison: ['2025/2026', Validators.required]
    });
  }

  ngOnInit(): void {
    this.initializeComponent();
  }

  private initializeComponent(): void {
    // Get current user ID synchronously
    this.currentCoachId = this.userService.getCurrentUserId();
    
    if (this.currentCoachId) {
      this.isInitialized = true;
      this.errorMessage = '';
      console.log('Component initialized with coach ID:', this.currentCoachId);
    } else {
      // Try one more time after a short delay
      setTimeout(() => {
        this.currentCoachId = this.userService.getCurrentUserId();
        if (this.currentCoachId) {
          this.isInitialized = true;
          this.errorMessage = '';
          console.log('Component initialized (delayed) with coach ID:', this.currentCoachId);
          this.cdr.detectChanges();
        } else {
          this.errorMessage = 'Utilisateur non identifié. Veuillez vous reconnecter.';
          console.error('No coach ID found');
          this.cdr.detectChanges();
        }
      }, 500);
    }
    
    this.cdr.detectChanges();
  }

  onFileChange(event: any): void {
    const file = event.target.files[0];
    if (file) {
      this.handleFile(file);
      // Reset the input value to allow selecting the same file again
      event.target.value = '';
    }
  }

  onDrop(event: DragEvent): void {
    event.preventDefault();
    this.isDragover = false;
    const files = event.dataTransfer?.files;
    if (files && files.length > 0) {
      this.handleFile(files[0]);
      // Force change detection
      this.cdr.detectChanges();
    }
  }

  onDragOver(event: DragEvent): void {
    event.preventDefault();
    this.isDragover = true;
  }

  onDragLeave(event: DragEvent): void {
    event.preventDefault();
    this.isDragover = false;
  }

  removeFile(event: Event): void {
    event.stopPropagation();
    this.selectedFile = null;
    this.uploadForm.patchValue({ file: null });
    this.errorMessage = '';
    
    // Reset file input
    const fileInput = document.getElementById('file') as HTMLInputElement;
    if (fileInput) {
      fileInput.value = '';
    }
    
    // Force change detection
    this.cdr.detectChanges();
  }

  handleFile(file: File): void {
    // Validate file size
    if (file.size > 50 * 1024 * 1024) {
      this.errorMessage = 'Fichier trop volumineux (max 50MB)';
      this.selectedFile = null;
      this.uploadForm.patchValue({ file: null });
      this.cdr.detectChanges();
      return;
    }

    // Validate file type
    const allowedExtensions = ['.xlsx', '.xls', '.pdf', '.doc', '.docx', '.jpg', '.jpeg', '.png', '.json', '.txt'];
    const fileExtension = '.' + file.name.split('.').pop()?.toLowerCase();
    if (!allowedExtensions.includes(fileExtension)) {
      this.errorMessage = 'Format de fichier non supporté';
      this.selectedFile = null;
      this.uploadForm.patchValue({ file: null });
      this.cdr.detectChanges();
      return;
    }
    
    this.selectedFile = file;
    this.uploadForm.patchValue({ file: file });
    this.errorMessage = '';
    
    // Manually update form control validity
    this.uploadForm.get('file')?.updateValueAndValidity();
    
    // Force change detection
    this.cdr.detectChanges();
  }

  onSubmit(): void {
    // Check if file exists
    if (!this.selectedFile) {
      this.errorMessage = 'Veuillez sélectionner un fichier';
      this.cdr.detectChanges();
      return;
    }

    // Ensure we have a valid coach ID before submitting
    if (!this.currentCoachId) {
      // Try to get it again
      this.currentCoachId = this.userService.getCurrentUserId();
      
      if (!this.currentCoachId) {
        this.errorMessage = 'Utilisateur non identifié. Veuillez vous reconnecter.';
        this.cdr.detectChanges();
        return;
      }
    }

    this.processing = true;
    this.uploadProgress = 0;
    this.errorMessage = '';
    this.successMessage = '';
    
    const interval = setInterval(() => {
      if (this.uploadProgress < 90) {
        this.uploadProgress += 10;
        this.cdr.detectChanges();
      }
    }, 300);

    this.aiService.uploadFile(
      this.selectedFile, 
      this.uploadForm.value.saison,
      this.currentCoachId
    ).subscribe({
      next: (response) => {
        clearInterval(interval);
        this.uploadProgress = 100;
        this.result = response;
        
        this.graphiques = [];
        if (response.graphiques) {
          Object.keys(response.graphiques).forEach(key => {
            const base64 = response.graphiques![key];
            if (base64 && typeof base64 === 'string' && base64.length > 0) {
              const url = this.sanitizer.bypassSecurityTrustUrl(`data:image/png;base64,${base64}`);
              this.graphiques.push({ nom: key, url: url });
            }
          });
        }
        
        if (response.success) {
          this.successMessage = `${response.saved.length} athlète(s) importé(s) avec succès`;
          const invalidCount = response.invalid ? Object.keys(response.invalid).length : 0;
          if (invalidCount > 0) {
            this.successMessage += `, ${invalidCount} licence(s) invalide(s)`;
          }
        } else {
          this.errorMessage = response.message || 'Erreur lors de l\'analyse';
        }
        
        this.processing = false;
        this.cdr.detectChanges();
      },
      error: (err) => {
        clearInterval(interval);
        this.errorMessage = err.error?.error || 'Erreur de communication avec le serveur';
        this.processing = false;
        this.cdr.detectChanges();
      }
    });
  }

  resetForm(): void {
    this.selectedFile = null;
    this.uploadForm.reset({ saison: '2025/2026' });
    this.result = null;
    this.graphiques = [];
    this.errorMessage = '';
    this.successMessage = '';
    this.processing = false;
    this.uploadProgress = 0;
    
    // Reset file input
    const fileInput = document.getElementById('file') as HTMLInputElement;
    if (fileInput) {
      fileInput.value = '';
    }
    
    this.cdr.detectChanges();
  }

  viewResults(): void {
    if (this.result?.saved.length) {
      this.router.navigate(['/coach/athlete-table'], { 
        state: { result: this.result } 
      });
    }
  }
}