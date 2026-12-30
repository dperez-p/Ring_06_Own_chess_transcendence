package com.transcendence.chess.game;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class GameBroadcaster {

    private final SimpMessagingTemplate messaging;

    public GameBroadcaster(SimpMessagingTemplate messaging) {
        this.messaging = messaging;
    }

    // Runs ONLY if the transaction that published the event committed successfully.
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onGameUpdated(GameUpdatedEvent event) {
        messaging.convertAndSend("/topic/games/" + event.game().id(), event.game());
    }
}
