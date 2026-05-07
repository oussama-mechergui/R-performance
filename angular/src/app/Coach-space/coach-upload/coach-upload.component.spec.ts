import { ComponentFixture, TestBed } from '@angular/core/testing';

import { CoachUploadComponent } from './coach-upload.component';

describe('CoachUploadComponent', () => {
  let component: CoachUploadComponent;
  let fixture: ComponentFixture<CoachUploadComponent>;

  beforeEach(() => {
    TestBed.configureTestingModule({
      declarations: [CoachUploadComponent]
    });
    fixture = TestBed.createComponent(CoachUploadComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
