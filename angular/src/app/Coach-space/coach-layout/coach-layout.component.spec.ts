import { ComponentFixture, TestBed } from '@angular/core/testing';

import { CoachLayoutComponent } from './coach-layout.component';

describe('CoachLayoutComponent', () => {
  let component: CoachLayoutComponent;
  let fixture: ComponentFixture<CoachLayoutComponent>;

  beforeEach(() => {
    TestBed.configureTestingModule({
      declarations: [CoachLayoutComponent]
    });
    fixture = TestBed.createComponent(CoachLayoutComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
