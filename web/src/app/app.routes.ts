import { Routes } from '@angular/router';
import { authGuard, guestGuard } from './core/auth.guard';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'app/dashboard' },
  { path: 'login', canActivate: [guestGuard], loadComponent: () => import('./features/auth/login.component').then(m => m.LoginComponent) },
  { path: 'register', canActivate: [guestGuard], loadComponent: () => import('./features/auth/register.component').then(m => m.RegisterComponent) },
  {
    path: 'app',
    canActivate: [authGuard],
    loadComponent: () => import('./layout/shell.component').then(m => m.ShellComponent),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      { path: 'dashboard', loadComponent: () => import('./features/dashboard/dashboard.component').then(m => m.DashboardComponent) },
      { path: 'games', loadComponent: () => import('./features/games/games.component').then(m => m.GamesComponent) },
      { path: 'games/:id', loadComponent: () => import('./features/games/game-profile.component').then(m => m.GameProfileComponent) },
      { path: 'statistics', loadComponent: () => import('./features/statistics/statistics.component').then(m => m.StatisticsComponent) },
      { path: 'inventory', loadComponent: () => import('./features/inventory/inventory.component').then(m => m.InventoryComponent) },
      { path: 'matches', loadComponent: () => import('./features/matches/matches.component').then(m => m.MatchesComponent) },
      { path: 'challenges', loadComponent: () => import('./features/challenges/challenges.component').then(m => m.ChallengesComponent) },
      { path: 'compare', loadComponent: () => import('./features/compare/compare.component').then(m => m.CompareComponent) },
      { path: 'settings/accounts', loadComponent: () => import('./features/settings/settings.component').then(m => m.SettingsComponent) }
    ]
  },
  { path: '**', redirectTo: 'app/dashboard' }
];
