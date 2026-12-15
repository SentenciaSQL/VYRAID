import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';

@Component({
  selector: 'app-register',
  imports: [FormsModule, RouterLink],
  templateUrl: './register.component.html',
  styleUrl: './auth.scss'
})
export class RegisterComponent {
  email = '';
  displayName = '';
  password = '';
  error = '';
  loading = false;

  constructor(private auth: AuthService, private router: Router) {}

  submit() {
    this.loading = true;
    this.error = '';
    this.auth.register({ email: this.email, displayName: this.displayName, password: this.password }).subscribe({
      next: () => this.router.navigateByUrl('/app/dashboard'),
      error: (err) => {
        this.loading = false;
        this.error = err.error?.message || 'No se pudo crear la cuenta.';
      }
    });
  }
}
