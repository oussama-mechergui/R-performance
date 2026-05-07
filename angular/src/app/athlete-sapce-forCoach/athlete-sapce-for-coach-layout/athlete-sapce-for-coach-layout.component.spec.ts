import { ComponentFixture, TestBed } from '@angular/core/testing';

import { AthleteSapceForCoachLayoutComponent } from './athlete-sapce-for-coach-layout.component';

describe('AthleteSapceForCoachLayoutComponent', () => {
  let component: AthleteSapceForCoachLayoutComponent;
  let fixture: ComponentFixture<AthleteSapceForCoachLayoutComponent>;

  beforeEach(() => {
    TestBed.configureTestingModule({
      declarations: [AthleteSapceForCoachLayoutComponent]
    });
    fixture = TestBed.createComponent(AthleteSapceForCoachLayoutComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
