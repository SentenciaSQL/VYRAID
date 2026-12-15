import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../core/api.service';

@Component({
  selector: 'app-inventory',
  imports: [FormsModule],
  templateUrl: './inventory.component.html',
  styleUrl: './inventory.component.scss'
})
export class InventoryComponent implements OnInit {
  accounts: any[] = [];
  selected = '';
  q = ''; rarity = ''; category = '';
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
    this.api.get<any[]>(`/inventory/${this.selected}`, { q: this.q, rarity: this.rarity, category: this.category })
      .subscribe((items) => this.items = items);
  }
}
