import { ComponentFixture, TestBed } from '@angular/core/testing';

import { AthleteLayoutComponent } from './athlete-layout.component';

describe('AthleteLayoutComponent', () => {
  let component: AthleteLayoutComponent;
  let fixture: ComponentFixture<AthleteLayoutComponent>;

  beforeEach(() => {
    TestBed.configureTestingModule({
      declarations: [AthleteLayoutComponent]
    });
    fixture = TestBed.createComponent(AthleteLayoutComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
