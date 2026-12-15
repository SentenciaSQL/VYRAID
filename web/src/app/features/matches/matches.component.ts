import { Component, OnInit } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../core/api.service';

@Component({
  selector: 'app-matches',
  imports: [DatePipe, FormsModule],
  templateUrl: './matches.component.html'
})
export class MatchesComponent implements OnInit {
  accounts: any[] = [];
  selected = '';
  page = 0;
  data: any = { items: [], totalPages: 0 };
  Math = Math;
  constructor(private api: ApiService) {}
  ngOnInit() {
    this.api.get<any[]>('/connected-accounts').subscribe((a) => {
      this.accounts = a;
      if (a[0]) { this.selected = a[0].id; this.load(); }
    });
  }
  load() {
    if (!this.selected) return;
    this.api.get(`/matches/${this.selected}`, { page: this.page, size: 20 }).subscribe((d) => this.data = d);
  }
}
