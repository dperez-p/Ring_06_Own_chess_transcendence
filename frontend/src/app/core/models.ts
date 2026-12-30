export type GameStatus = 'IN_PROGRESS' | 'CHECKMATE' | 'STALEMATE' | 'DRAW';
export type Color = 'WHITE' | 'BLACK';

// Mirrors GameResponse in the backend.
export interface Game {
  id: number;
  whiteId: number;
  blackId: number | null;
  status: GameStatus;
  fen: string;
  turn: Color;
  winnerId: number | null;
  waitingForOpponent: boolean;
  whiteName: string | null;
  blackName: string | null;
}

// Mirrors MoveResponse in the backend.
export interface MoveInfo {
  number: number;
  from: string;
  to: string;
  promotion: string | null;
  fen: string;
}

// Mirrors MoveRequest in the backend.
export interface MoveRequest {
  from: string;
  to: string;
  promotion: string | null;
}

// Mirrors StatsResponse in the backend.
export interface Stats {
  played: number;
  wins: number;
  losses: number;
  draws: number;
  inProgress: number;
}
