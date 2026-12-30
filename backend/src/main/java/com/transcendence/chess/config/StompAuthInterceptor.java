package com.transcendence.chess.config;

import java.util.List;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import com.transcendence.chess.auth.JwtService;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;

// Runs on every STOMP message the clients send to the server.
@Component
public class StompAuthInterceptor implements ChannelInterceptor {

    private static final String GAME_TOPIC_PREFIX = "/topic/games/";

    private final JwtService jwtService;

    public StompAuthInterceptor(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor =
                MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        // Heartbeats have no command: nothing to check.
        if (accessor == null || accessor.getCommand() == null) {
            return message;
        }

        switch (accessor.getCommand()) {
            case CONNECT -> {
                // The user is stored in the session and reused by later messages.
                accessor.setUser(authenticate(accessor.getFirstNativeHeader("Authorization")));
            }
            case SUBSCRIBE -> {
                if (accessor.getUser() == null) {
                    throw new MessagingException("Not authenticated");
                }
                String destination = accessor.getDestination();
                if (destination == null || !destination.startsWith(GAME_TOPIC_PREFIX)) {
                    throw new MessagingException("Subscription not allowed");
                }
            }
            case SEND -> {
                // Clients only listen: without this rule they could publish fake
                // updates to /topic/games/{id} and every subscriber would believe them.
                throw new MessagingException("Clients cannot send messages");
            }
            default -> { }
        }
        return message;
    }

    private Authentication authenticate(String header) {
        if (header == null || !header.startsWith("Bearer ")) {
            throw new MessagingException("Missing token");
        }
        try {
            Claims claims = jwtService.parse(header.substring(7));
            Long userId = Long.valueOf(claims.getSubject());
            return new UsernamePasswordAuthenticationToken(userId, null, List.of());
        } catch (JwtException | IllegalArgumentException e) {
            throw new MessagingException("Invalid token");
        }
    }
}
