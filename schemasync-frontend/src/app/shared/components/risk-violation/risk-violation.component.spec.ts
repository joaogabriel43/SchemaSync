import { ComponentFixture, TestBed } from '@angular/core/testing';
import { RiskViolationComponent } from './risk-violation.component';

describe('RiskViolationComponent', () => {
  let component: RiskViolationComponent;
  let fixture: ComponentFixture<RiskViolationComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [RiskViolationComponent]
    }).compileComponents();
    
    fixture = TestBed.createComponent(RiskViolationComponent);
    component = fixture.componentInstance;
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should return correct severity class', () => {
    component.severity = 'BREAKING';
    expect(component.getSeverityClass()).toBe('severity-breaking');
    
    component.severity = 'WARNING';
    expect(component.getSeverityClass()).toBe('severity-warning');
  });
});
