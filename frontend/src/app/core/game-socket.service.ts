import { Injectable, inject } from '@angular/core';
import { Client, IMessage } from '@stomp/stompjs';
import { Observable } from 'rxjs';

import { AuthService } from './auth.service';
import { Game } from './models';

@Injectable({ providedIn: 'root' })
export class GameSocketService {
  private auth = inject(AuthService);

  // Emits every game update pushed by the server for this game.
  // It also emits null each time the socket (re)connects: a hint that the caller
  // should reload the state from the REST API, in case it missed some updates.
  // Unsubscribing closes the connection.
  watch(gameId: number): Observable<Game | null> {
    return new Observable<Game | null>((subscriber) => {
      const scheme = location.protocol === 'https:' ? 'wss' : 'ws';

      const client = new Client({
        brokerURL: `${scheme}://${location.host}/ws`,
        // The JWT travels in the STOMP CONNECT frame (browsers cannot set headers
        // on the WebSocket handshake itself).
        connectHeaders: { Authorization: `Bearer ${this.auth.token()}` },
        reconnectDelay: 3000,
        onConnect: () => {
          subscriber.next(null);
          client.subscribe(`/topic/games/${gameId}`, (msg: IMessage) => {
            subscriber.next(JSON.parse(msg.body) as Game);
          });
        },
        // For example an expired token: stop instead of retrying forever.
        onStompError: () => {
          void client.deactivate();
        },
      });

      client.activate();

      // Teardown: runs when the subscriber unsubscribes (component destroyed).
      return () => {
        void client.deactivate();
      };
    });
  }
}
