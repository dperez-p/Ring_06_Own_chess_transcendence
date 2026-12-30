import { Component, DestroyRef, computed, effect, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute } from '@angular/router';

import { AuthService } from '../../core/auth.service';
import { parseFen } from '../../core/fen';
import { GameService } from '../../core/game.service';
import { GameSocketService } from '../../core/game-socket.service';
import { Game, MoveInfo } from '../../core/models';

const FILES = ['a', 'b', 'c', 'd', 'e', 'f', 'g', 'h'];

const GLYPHS: Record<string, string> = {
  k: '♚', q: '♛', r: '♜', b: '♝', n: '♞', p: '♟',
};

interface Square {
  name: string;        // "e4"
  glyph: string;       // piece symbol or ''
  white: boolean;      // is the piece white?
  dark: boolean;       // square colour
}

@Component({
  selector: 'app-game',
  standalone: true,
  template: `
    <main class="mx-auto w-full max-w-xl p-4">
      @if (game(); as g) {
        <p class="mb-1 text-sm text-gray-600">
        White: {{ g.whiteName }} &middot; Black: {{ g.blackName ?? '...' }}
        </p>
        <p class="mb-2 font-semibold">{{ statusText() }}</p>
        @if (message()) {
          <p class="mb-2 text-red-600">{{ message() }}</p>
        }

        <div class="grid grid-cols-8 border-2 border-gray-800">
          @for (sq of squares(); track sq.name) {
            <button
              class="aspect-square flex items-center justify-center text-[length:clamp(1.6rem,7.5vw,3.2rem)] leading-none"
              [class.bg-amber-200]="!sq.dark"
              [class.bg-amber-700]="sq.dark"
              [class.ring-4]="sq.name === selected()"
              [class.ring-blue-500]="sq.name === selected()"
              [class.ring-inset]="sq.name === selected()"
              [attr.aria-label]="sq.name"
              (click)="onSquare(sq.name)"
            >
              <span [class.piece-white]="sq.white" [class.piece-black]="!sq.white">{{ sq.glyph }}</span>
            </button>
          }
        </div>

        <h2 class="mb-1 mt-4 font-semibold">Moves</h2>
        <ol class="flex flex-wrap gap-x-3 text-sm">
          @for (m of moves(); track m.number) {
            <li>{{ m.number }}. {{ m.from }}-{{ m.to }}</li>
          }
        </ol>
      } @else {
        <p>Loading...</p>
      }
    </main>
  `,
})
export class GameComponent {
  private route = inject(ActivatedRoute);
  private games = inject(GameService);
  private socket = inject(GameSocketService);
  private auth = inject(AuthService);
  private destroyRef = inject(DestroyRef);

  private gameId = Number(this.route.snapshot.paramMap.get('id'));

  protected game = signal<Game | null>(null);
  protected moves = signal<MoveInfo[]>([]);
  protected legal = signal<string[]>([]);
  protected selected = signal<string | null>(null);
  protected message = signal('');

  // 'WHITE', 'BLACK' or null when the user is only watching.
  protected myColor = computed(() => {
    const g = this.game();
    const me = this.auth.user()?.id;
    if (!g || me === undefined) { return null; }
    if (g.whiteId === me) { return 'WHITE'; }
    if (g.blackId === me) { return 'BLACK'; }
    return null;
  });

  protected squares = computed<Square[]>(() => {
    const g = this.game();
    if (!g) { return []; }
    const grid = parseFen(g.fen);
    const list: Square[] = [];
    for (let row = 0; row < 8; row++) {
      for (let col = 0; col < 8; col++) {
        const piece = grid[row][col];
        list.push({
          name: FILES[col] + (8 - row),
          glyph: piece ? GLYPHS[piece.toLowerCase()] : '',
          white: piece !== null && piece === piece.toUpperCase(),
          dark: (row + col) % 2 === 1,
        });
      }
    }
    // Black plays from the top: flip the board by reversing the list.
    return this.myColor() === 'BLACK' ? list.reverse() : list;
  });

  protected statusText = computed(() => {
    const g = this.game();
    if (!g) { return ''; }
    if (g.waitingForOpponent) { return 'Waiting for an opponent...'; }
    if (g.status === 'CHECKMATE') { return 'Checkmate.'; }
    if (g.status === 'STALEMATE' || g.status === 'DRAW') { return 'Draw.'; }
    return g.turn === this.myColor() ? 'Your turn' : g.turn === 'WHITE' ? "White's turn" : "Black's turn";
  });

  constructor() {
    // Reload the legal moves whenever the game OR the logged-in user changes.
    // Needed on page refresh: the game can arrive before /api/auth/me does.
    effect(() => {
      const g = this.game();
      const myTurn =
        g !== null && g.status === 'IN_PROGRESS' && !g.waitingForOpponent && g.turn === this.myColor();
      if (myTurn) {
        this.games.legalMoves(this.gameId).subscribe((l) => this.legal.set(l));
      } else {
        this.legal.set([]);
      }
    });

    this.load();
    // null = (re)connected: reload from REST. Otherwise apply the pushed state.
    this.socket
      .watch(this.gameId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((g) => (g ? this.applyGame(g) : this.load()));
  }

  private load(): void {
    this.games.get(this.gameId).subscribe((g) => this.applyGame(g));
  }

  private applyGame(g: Game): void {
    this.game.set(g);
    this.selected.set(null);
    this.games.moves(this.gameId).subscribe((m) => this.moves.set(m));
  }

  protected onSquare(name: string): void {
    this.message.set('');
    const from = this.selected();
    if (from === null) {
      // Select only squares that start at least one legal move.
      if (this.legal().some((m) => m.startsWith(name))) { this.selected.set(name); }
      return;
    }
    if (name === from) { this.selected.set(null); return; }
    const candidate = this.legal().find((m) => m.startsWith(from + name));
    if (!candidate) {
      // Not a legal destination: maybe the user picked another piece.
      this.selected.set(this.legal().some((m) => m.startsWith(name)) ? name : null);
      return;
    }
    // Moves like "e7e8q" carry the promotion letter; we promote to the one offered first.
    const promotion = candidate.length > 4 ? candidate[4] : null;
    this.games.move(this.gameId, { from, to: name, promotion }).subscribe({
      next: (g) => this.applyGame(g),
      error: () => this.message.set('Move rejected by the server.'),
    });
  }
}
