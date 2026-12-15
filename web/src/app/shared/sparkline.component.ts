import { Component, Input } from '@angular/core';

@Component({
  selector: 'app-sparkline',
  template: `
    <svg [attr.viewBox]="'0 0 ' + width + ' ' + height" class="spark" preserveAspectRatio="none">
      <polyline [attr.points]="points" fill="none" stroke="url(#g)" stroke-width="2.5" />
      <defs>
        <linearGradient id="g" x1="0" x2="1">
          <stop offset="0%" stop-color="#3b82ff" />
          <stop offset="100%" stop-color="#22e0ff" />
        </linearGradient>
      </defs>
    </svg>
  `,
  styles: [`.spark { width: 100%; height: 72px; }`]
})
export class SparklineComponent {
  @Input() values: number[] = [];
  width = 240;
  height = 72;

  get points(): string {
    if (!this.values.length) return '';
    const max = Math.max(...this.values, 1);
    const min = Math.min(...this.values, 0);
    const span = max - min || 1;
    return this.values.map((v, i) => {
      const x = (i / Math.max(this.values.length - 1, 1)) * this.width;
      const y = this.height - ((v - min) / span) * (this.height - 8) - 4;
      return `${x},${y}`;
    }).join(' ');
  }
}
