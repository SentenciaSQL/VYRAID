import { Component, OnInit } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../core/api.service';
import { SparklineComponent } from '../../shared/sparkline.component';

@Component({
  selector: 'app-statistics',
  imports: [DatePipe, FormsModule, SparklineComponent],
  templateUrl: './statistics.component.html'
})
export class StatisticsComponent implements OnInit {
  accounts: any[] = [];
  selected = '';
  stats: any[] = [];
  constructor(private api: ApiService) {}
  ngOnInit() {
    this.api.get<any[]>('/connected-accounts').subscribe((a) => {
      this.accounts = a;
      if (a[0]) { this.selected = a[0].id; this.load(); }
    });
  }
  load() {
    if (!this.selected) return;
    this.api.get<any[]>(`/statistics/${this.selected}`).subscribe((s) => this.stats = s);
  }
  series(stat: any) {
    return (stat.metrics || []).map((m: any) => Number(m.value) || 0);
  }
}
