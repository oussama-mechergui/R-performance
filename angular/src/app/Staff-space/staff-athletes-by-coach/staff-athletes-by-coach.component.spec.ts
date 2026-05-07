import { ComponentFixture, TestBed } from '@angular/core/testing';

import { StaffAthletesByCoachComponent } from './staff-athletes-by-coach.component';

describe('StaffAthletesByCoachComponent', () => {
  let component: StaffAthletesByCoachComponent;
  let fixture: ComponentFixture<StaffAthletesByCoachComponent>;

  beforeEach(() => {
    TestBed.configureTestingModule({
      declarations: [StaffAthletesByCoachComponent]
    });
    fixture = TestBed.createComponent(StaffAthletesByCoachComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
