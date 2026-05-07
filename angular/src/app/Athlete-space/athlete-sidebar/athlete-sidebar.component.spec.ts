import { ComponentFixture, TestBed } from '@angular/core/testing';

import { AthleteSidebarComponent } from './athlete-sidebar.component';

describe('AthleteSidebarComponent', () => {
  let component: AthleteSidebarComponent;
  let fixture: ComponentFixture<AthleteSidebarComponent>;

  beforeEach(() => {
    TestBed.configureTestingModule({
      declarations: [AthleteSidebarComponent]
    });
    fixture = TestBed.createComponent(AthleteSidebarComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
