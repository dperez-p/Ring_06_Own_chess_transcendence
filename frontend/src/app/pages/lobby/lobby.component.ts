import { Component, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';

import { AuthService } from '../../core/auth.service';
import { GameService } from '../../core/game.service';
import { Game } from '../../core/models';

@Component({
  selector: 'app-lobby',
  standalone: true,
  imports: [RouterLink],
  template: `
    <main class="mx-auto w-full max-w-2xl p-4">
      <h1 class="mb-4 text-2xl font-bold">
        Hello, {{ auth.user()?.username }}
      </h1>

      <button class="btn mb-6" (click)="create()">New game</button>

      @if (error()) {
        <p class="mb-4 text-red-600">{{ error() }}</p>
      }

      <h2 class="mb-2 text-lg font-semibold">Open games</h2>
      @if (open().length === 0) {
        <p class="mb-6 text-gray-500">Nobody is waiting for an opponent.</p>
      } @else {
        <ul class="mb-6 space-y-2">
          @for (g of open(); track g.id) {
            <li class="flex items-center justify-between rounded border bg-white p-3">
              <span>Game #{{ g.id }} - {{ g.whiteName }} is waiting</span>
              <button class="btn-secondary" (click)="join(g.id)">Join</button>
            </li>
          }
        </ul>
      }

      <h2 class="mb-2 text-lg font-semibold">My games</h2>
      @if (mine().length === 0) {
        <p class="text-gray-500">You have no games yet.</p>
      } @else {
        <ul class="space-y-2">
          @for (g of mine(); track g.id) {
            <li class="flex items-center justify-between rounded border bg-white p-3">
              <span>{{ g.whiteName }} vs {{ g.blackName ?? '...' }} - {{ g.status }}</span>
              <a class="text-blue-600 underline" [routerLink]="['/games', g.id]">Open</a>
            </li>
          }
        </ul>
      }
    </main>
  `,
})
export class LobbyComponent {
  protected auth = inject(AuthService);
  private games = inject(GameService);
  private router = inject(Router);

  protected open = signal<Game[]>([]);
  protected mine = signal<Game[]>([]);
  protected error = signal('');

  constructor() {
    this.refresh();
  }

  private refresh(): void {
    this.games.openGames().subscribe((g) => this.open.set(g));
    this.games.myGames().subscribe((g) => this.mine.set(g));
  }

  protected create(): void {
    this.games.create().subscribe({
      next: (g) => this.router.navigate(['/games', g.id]),
      error: () => this.error.set('Could not create the game.'),
    });
  }

  protected join(id: number): void {
    this.games.join(id).subscribe({
      next: () => this.router.navigate(['/games', id]),
      // Someone else may have joined first (409): show the real state again.
      error: () => {
        this.error.set('Could not join that game.');
        this.refresh();
      },
    });
  }
}
