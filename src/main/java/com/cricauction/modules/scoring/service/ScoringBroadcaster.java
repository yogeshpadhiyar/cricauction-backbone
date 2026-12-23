package com.cricauction.modules.scoring.service;

import com.cricauction.modules.scoring.dto.ws.ScoringWebSocketEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class ScoringBroadcaster {

    private final SimpMessagingTemplate messagingTemplate;

    public void broadcastScoringEvent(String matchPublicId, String eventType, Object payload) {
        String destination = "/topic/matches/" + matchPublicId + "/scoring";
        ScoringWebSocketEvent event = ScoringWebSocketEvent.builder()
                .eventType(eventType)
                .matchId(matchPublicId)
                .payload(payload)
                .build();
        try {
            messagingTemplate.convertAndSend(destination, event);
            messagingTemplate.convertAndSend("/topic/matches/" + matchPublicId, event);
            log.debug("Broadcasted [{}] to [{}]", eventType, destination);
        } catch (Exception ex) {
            log.warn("Failed to broadcast scoring event [{}] to [{}]: {}", eventType, destination, ex.getMessage());
        }
    }
}
