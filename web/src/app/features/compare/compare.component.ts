import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../core/api.service';

@Component({
  selector: 'app-compare',
  imports: [FormsModule],
  templateUrl: './compare.component.html'
})
export class CompareComponent implements OnInit {
  accounts: any[] = [];
  leftAccountId = '';
  rightIdentifier = '';
  mode = 'overall';
  result: any;
  error = '';
  constructor(private api: ApiService) {}
  ngOnInit() {
    this.api.get<any[]>('/connected-accounts').subscribe((a) => {
      this.accounts = a;
      if (a[0]) this.leftAccountId = a[0].id;
    });
  }
  compare() {
    this.error = '';
    this.api.post('/comparisons', {
      leftAccountId: this.leftAccountId,
      rightIdentifier: this.rightIdentifier,
      mode: this.mode
    }).subscribe({
      next: (res) => this.result = res,
      error: (err) => this.error = err.error?.message || 'No se pudo comparar.'
    });
  }
}
