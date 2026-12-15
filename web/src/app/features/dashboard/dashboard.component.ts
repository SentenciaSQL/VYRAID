import { Component, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';
import { DatePipe } from '@angular/common';
import { ApiService } from '../../core/api.service';
import { SparklineComponent } from '../../shared/sparkline.component';

@Component({
  selector: 'app-dashboard',
  imports: [RouterLink, DatePipe, SparklineComponent],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.scss'
})
export class DashboardComponent implements OnInit {
  data: any = null;
  error = '';
  loading = true;

  constructor(private api: ApiService) {}

  ngOnInit() {
    this.api.get<any>('/dashboard').subscribe({
      next: (data) => { this.data = data; this.loading = false; },
      error: (err) => { this.error = err.error?.message || 'No se pudo cargar el panel.'; this.loading = false; }
    });
  }

  values(metrics: any[]): number[] {
    return (metrics || []).slice(0, 8).map((m) => Number(m.value) || 0);
  }
}
