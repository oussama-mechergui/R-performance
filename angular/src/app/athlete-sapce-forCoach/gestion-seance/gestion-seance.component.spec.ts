import { ComponentFixture, TestBed } from '@angular/core/testing';

import { GestionSeanceComponent } from './gestion-seance.component';

describe('GestionSeanceComponent', () => {
  let component: GestionSeanceComponent;
  let fixture: ComponentFixture<GestionSeanceComponent>;

  beforeEach(() => {
    TestBed.configureTestingModule({
      declarations: [GestionSeanceComponent]
    });
    fixture = TestBed.createComponent(GestionSeanceComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
