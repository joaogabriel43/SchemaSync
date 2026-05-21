import { Component, Input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';

@Component({
  selector: 'app-risk-violation',
  standalone: true,
  imports: [CommonModule, MatCardModule, MatIconModule],
  template: `
    <mat-card [ngClass]="getSeverityClass()" class="violation-card">
      <mat-card-header>
        <mat-icon mat-card-avatar>{{ getIcon() }}</mat-icon>
        <mat-card-title>{{ severity }} Violation</mat-card-title>
        <mat-card-subtitle>Estimated Lock Time: {{ estimatedLockTimeMs }}ms</mat-card-subtitle>
      </mat-card-header>
      <mat-card-content>
        <p>{{ description }}</p>
      </mat-card-content>
    </mat-card>
  `,
  styles: [`
    .violation-card { margin-bottom: 1rem; border-left: 4px solid transparent; }
    .severity-breaking { border-left-color: #f44336; background-color: #ffebee; color: #b71c1c; }
    .severity-warning { border-left-color: #ff9800; background-color: #fff3e0; color: #e65100; }
    .severity-info { border-left-color: #2196f3; background-color: #e3f2fd; color: #0d47a1; }
  `]
})
export class RiskViolationComponent {
  @Input() severity!: 'BREAKING' | 'WARNING' | 'INFO';
  @Input() description!: string;
  @Input() estimatedLockTimeMs!: number;

  getSeverityClass() {
    return `severity-${this.severity?.toLowerCase()}`;
  }

  getIcon() {
    switch (this.severity) {
      case 'BREAKING': return 'error';
      case 'WARNING': return 'warning';
      case 'INFO': return 'info';
      default: return 'help';
    }
  }
}
