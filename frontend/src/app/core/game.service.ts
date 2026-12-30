import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import { Game, MoveInfo, MoveRequest, Stats } from './models';

// REST calls to the games API. The auth interceptor adds the token to all of them.
@Injectable({ providedIn: 'root' })
export class GameService {
  private http = inject(HttpClient);

  create(): Observable<Game> {
    return this.http.post<Game>('/api/games', {});
  }

  openGames(): Observable<Game[]> {
    return this.http.get<Game[]>('/api/games/open');
  }

  myGames(): Observable<Game[]> {
    return this.http.get<Game[]>('/api/games/mine');
  }

  get(id: number): Observable<Game> {
    return this.http.get<Game>(`/api/games/${id}`);
  }

  join(id: number): Observable<Game> {
    return this.http.post<Game>(`/api/games/${id}/join`, {});
  }

  moves(id: number): Observable<MoveInfo[]> {
    return this.http.get<MoveInfo[]>(`/api/games/${id}/moves`);
  }

  legalMoves(id: number): Observable<string[]> {
    return this.http.get<string[]>(`/api/games/${id}/legal-moves`);
  }

  move(id: number, move: MoveRequest): Observable<Game> {
    return this.http.post<Game>(`/api/games/${id}/moves`, move);
  }

  stats(): Observable<Stats> {
    return this.http.get<Stats>('/api/stats/me');
  }
}
