import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ConseilsAthleteComponent } from './conseils-athlete.component';

describe('ConseilsAthleteComponent', () => {
  let component: ConseilsAthleteComponent;
  let fixture: ComponentFixture<ConseilsAthleteComponent>;

  beforeEach(() => {
    TestBed.configureTestingModule({
      declarations: [ConseilsAthleteComponent]
    });
    fixture = TestBed.createComponent(ConseilsAthleteComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
