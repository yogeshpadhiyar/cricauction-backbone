package com.cricauction.modules.dm.dto.response;

import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConversationItemResponse {
    private String conversationId;
    private ParticipantDto participant;
    private LastMessageDto lastMessage;
    private long unreadCount;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ParticipantDto {
        private String userId;
        private String name;
        private String photo;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class LastMessageDto {
        private String text;
        private Instant sentAt;
        private boolean isFromMe;
    }
}
