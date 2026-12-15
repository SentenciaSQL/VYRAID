import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { DatePipe } from '@angular/common';
import { ApiService } from '../../core/api.service';

@Component({
  selector: 'app-game-profile',
  imports: [RouterLink, DatePipe],
  templateUrl: './game-profile.component.html',
  styleUrl: './game-profile.component.scss'
})
export class GameProfileComponent implements OnInit {
  game: any;
  account: any;
  profile: any;
  stats: any[] = [];
  error = '';
  syncing = false;
  message = '';

  constructor(private route: ActivatedRoute, private api: ApiService) {}

  ngOnInit() {
    const id = this.route.snapshot.paramMap.get('id')!;
    this.api.get(`/games/${id}`).subscribe((g) => this.game = g);
    this.api.get<any[]>('/connected-accounts').subscribe((accounts) => {
      this.account = accounts.find((a) => a.gameId === id);
      if (this.account) {
        this.api.get(`/profiles/${this.account.id}`).subscribe({
          next: (p) => this.profile = p,
          error: () => this.profile = null
        });
        this.api.get<any[]>(`/statistics/${this.account.id}`).subscribe((s) => this.stats = s);
      }
    });
  }

  sync() {
    if (!this.account) return;
    this.syncing = true;
    this.api.post(`/sync/${this.account.id}`).subscribe({
      next: (res: any) => {
        this.syncing = false;
        this.message = `Sincronización ${res.status}.`;
        this.ngOnInit();
      },
      error: (err) => {
        this.syncing = false;
        this.error = err.error?.message || 'No se pudo sincronizar.';
      }
    });
  }

  has(cap: string) {
    return this.game?.capabilities?.includes(cap);
  }
}
