import { Component, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';

@Component({
  selector: 'app-games',
  imports: [RouterLink],
  templateUrl: './games.component.html',
  styleUrl: './games.component.scss'
})
export class GamesComponent implements OnInit {
  games: any[] = [];
  constructor(private api: ApiService) {}
  ngOnInit() {
    this.api.get<any[]>('/games').subscribe((g) => this.games = g);
  }
  badge(status: string) {
    if (status === 'ACTIVE') return 'badge-active';
    if (status === 'PLANNED' || status === 'REQUIRES_APPROVAL') return 'badge-off';
    return 'badge-wait';
  }
}
