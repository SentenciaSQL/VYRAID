import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../core/api.service';

@Component({
  selector: 'app-challenges',
  imports: [FormsModule],
  template: `
    <section>
      <div class="page-title">
        <div>
          <h1>Desafíos</h1>
          <p>Solo se muestran si la integración declara la capacidad CHALLENGES y hay datos sincronizados.</p>
        </div>
        <select [(ngModel)]="selected" (ngModelChange)="load()">
          @for (a of accounts; track a.id) { <option [value]="a.id">{{ a.gameName }}</option> }
        </select>
      </div>
      <div class="grid" style="grid-template-columns:repeat(auto-fill,minmax(240px,1fr))">
        @for (c of items; track c.id) {
          <article class="card">
            <h3>{{ c.name }}</h3>
            <p class="muted">{{ c.description }}</p>
            <p>{{ c.progress }} / {{ c.objective }}</p>
            <span class="badge" [class.badge-active]="c.status==='COMPLETED'">{{ c.status }}</span>
          </article>
        } @empty { <div class="empty">Sin desafíos sincronizados.</div> }
      </div>
    </section>
  `
})
export class ChallengesComponent implements OnInit {
  accounts: any[] = [];
  selected = '';
  items: any[] = [];
  constructor(private api: ApiService) {}
  ngOnInit() {
    this.api.get<any[]>('/connected-accounts').subscribe((a) => {
      this.accounts = a;
      if (a[0]) { this.selected = a[0].id; this.load(); }
    });
  }
  load() {
    if (!this.selected) return;
    this.api.get<any[]>(`/challenges/${this.selected}`).subscribe((i) => this.items = i);
  }
}
