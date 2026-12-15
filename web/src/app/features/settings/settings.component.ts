import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { DatePipe } from '@angular/common';
import { ApiService } from '../../core/api.service';

@Component({
  selector: 'app-settings',
  imports: [FormsModule, DatePipe],
  templateUrl: './settings.component.html',
  styleUrl: './settings.component.scss'
})
export class SettingsComponent implements OnInit {
  games: any[] = [];
  accounts: any[] = [];
  steamId = '';
  riotId = '';
  message = '';
  error = '';

  constructor(private api: ApiService, private route: ActivatedRoute) {}

  ngOnInit() {
    const linked = this.route.snapshot.queryParamMap.get('linked');
    if (linked) {
      this.message = `Cuenta ${linked} vinculada. Ejecuta una sincronización para traer datos.`;
    }
    this.reload();
  }

  reload() {
    this.api.get<any[]>('/games').subscribe((g) => this.games = g);
    this.api.get<any[]>('/connected-accounts').subscribe((a) => this.accounts = a);
  }

  start(gameId: string) {
    this.error = '';
    this.api.post<any>(`/connected-accounts/${gameId}/link`).subscribe({
      next: (res) => {
        if (res.authorizationUrl) {
          window.location.href = res.authorizationUrl;
        } else if (res.status === 'RIOT_ID_REQUIRED') {
          this.message = 'Introduce tu Riot ID (Nombre#TAG) y pulsa Vincular LoL.';
        } else {
          this.message = res.status;
        }
      },
      error: (err) => this.error = err.error?.message || 'No se pudo iniciar la vinculación.'
    });
  }

  linkSteam() {
    this.api.post('/connected-accounts/steam/public', { vanityOrSteamId: this.steamId }).subscribe({
      next: () => { this.message = 'Perfil público de Steam vinculado.'; this.reload(); },
      error: (err) => this.error = err.error?.message
    });
  }

  linkLeague() {
    this.api.post('/connected-accounts/league-of-legends', { riotId: this.riotId }).subscribe({
      next: () => { this.message = 'Invocador vinculado (consulta pública).'; this.reload(); },
      error: (err) => this.error = err.error?.message
    });
  }

  unlink(id: string) {
    this.api.delete(`/connected-accounts/${id}`).subscribe(() => this.reload());
  }

  sync(id: string) {
    this.api.post(`/sync/${id}`).subscribe({
      next: (res: any) => { this.message = `Sincronización ${res.status}`; this.reload(); },
      error: (err) => this.error = err.error?.message
    });
  }
}
