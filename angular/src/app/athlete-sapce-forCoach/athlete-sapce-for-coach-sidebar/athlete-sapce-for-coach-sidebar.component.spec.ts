import { ComponentFixture, TestBed } from '@angular/core/testing';

import { AthleteSapceForCoachSidebarComponent } from './athlete-sapce-for-coach-sidebar.component';

describe('AthleteSapceForCoachSidebarComponent', () => {
  let component: AthleteSapceForCoachSidebarComponent;
  let fixture: ComponentFixture<AthleteSapceForCoachSidebarComponent>;

  beforeEach(() => {
    TestBed.configureTestingModule({
      declarations: [AthleteSapceForCoachSidebarComponent]
    });
    fixture = TestBed.createComponent(AthleteSapceForCoachSidebarComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
