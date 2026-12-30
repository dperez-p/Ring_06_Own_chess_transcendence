import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';

import { AuthService } from '../../core/auth.service';
import { GameService } from '../../core/game.service';
import { Game, Stats } from '../../core/models';

@Component({
  selector: 'app-stats',
  standalone: true,
  imports: [RouterLink],
  template: `
    <main class="mx-auto w-full max-w-2xl p-4">
      <h1 class="mb-4 text-2xl font-bold">My stats</h1>

      @if (stats(); as s) {
        <div class="mb-6 grid grid-cols-2 gap-3 sm:grid-cols-4">
          <div class="rounded border bg-white p-3 text-center">
            <p class="text-2xl font-bold">{{ s.wins }}</p>
            <p class="text-sm text-gray-500">Wins</p>
          </div>
          <div class="rounded border bg-white p-3 text-center">
            <p class="text-2xl font-bold">{{ s.losses }}</p>
            <p class="text-sm text-gray-500">Losses</p>
          </div>
          <div class="rounded border bg-white p-3 text-center">
            <p class="text-2xl font-bold">{{ s.draws }}</p>
            <p class="text-sm text-gray-500">Draws</p>
          </div>
          <div class="rounded border bg-white p-3 text-center">
            <p class="text-2xl font-bold">{{ s.played }}</p>
            <p class="text-sm text-gray-500">Played</p>
          </div>
        </div>
      } @else {
        <p class="mb-6">Loading...</p>
      }

      <h2 class="mb-2 text-lg font-semibold">History</h2>
      @if (history().length === 0) {
        <p class="text-gray-500">No games yet.</p>
      } @else {
        <ul class="space-y-2">
          @for (g of history(); track g.id) {
            <li class="flex items-center justify-between rounded border bg-white p-3">
              <span>{{ g.whiteName }} vs {{ g.blackName ?? '...' }}</span>
              <span class="flex items-center gap-3">
                <strong>{{ resultOf(g) }}</strong>
                <a class="text-blue-600 underline" [routerLink]="['/games', g.id]">Open</a>
              </span>
            </li>
          }
        </ul>
      }
    </main>
  `,
})
export class StatsComponent {
  private games = inject(GameService);
  private auth = inject(AuthService);

  protected stats = signal<Stats | null>(null);
  protected history = signal<Game[]>([]);

  constructor() {
    this.games.stats().subscribe((s) => this.stats.set(s));
    this.games.myGames().subscribe((g) => this.history.set(g));
  }

  // Result of a game from the point of view of the logged-in user.
  protected resultOf(g: Game): string {
    if (g.waitingForOpponent) { return 'Waiting'; }
    if (g.status === 'IN_PROGRESS') { return 'In progress'; }
    if (g.winnerId === null) { return 'Draw'; }
    return g.winnerId === this.auth.user()?.id ? 'Won' : 'Lost';
  }
}
