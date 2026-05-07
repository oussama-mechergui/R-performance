import { ComponentFixture, TestBed } from '@angular/core/testing';

import { EspaceAthleteForStaffComponent } from './espace-athlete-for-staff.component';

describe('EspaceAthleteForStaffComponent', () => {
  let component: EspaceAthleteForStaffComponent;
  let fixture: ComponentFixture<EspaceAthleteForStaffComponent>;

  beforeEach(() => {
    TestBed.configureTestingModule({
      declarations: [EspaceAthleteForStaffComponent]
    });
    fixture = TestBed.createComponent(EspaceAthleteForStaffComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
