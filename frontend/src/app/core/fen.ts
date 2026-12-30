// Turns the piece placement of a FEN into an 8x8 grid.
// Row 0 is rank 8 (Black's side), row 7 is rank 1. Each cell is a piece letter
// ("P" white pawn, "n" black knight...) or null for an empty square.
export function parseFen(fen: string): (string | null)[][] {
  const placement = fen.split(' ')[0];
  return placement.split('/').map((rank) => {
    const cells: (string | null)[] = [];
    for (const ch of rank) {
      if (ch >= '1' && ch <= '8') {
        // A digit means that many empty squares in a row.
        for (let i = 0; i < Number(ch); i++) {
          cells.push(null);
        }
      } else {
        cells.push(ch);
      }
    }
    return cells;
  });
}
