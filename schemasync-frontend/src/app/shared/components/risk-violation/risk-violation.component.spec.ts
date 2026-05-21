import { ComponentFixture, TestBed } from '@angular/core/testing';

import { RiskViolationComponent } from './risk-violation.component';

describe('RiskViolationComponent', () => {
  let component: RiskViolationComponent;
  let fixture: ComponentFixture<RiskViolationComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [RiskViolationComponent]
    })
    .compileComponents();
    
    fixture = TestBed.createComponent(RiskViolationComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
