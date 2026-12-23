package com.cricauction.modules.dm.dto.response;

import com.cricauction.modules.social.dto.response.PagedDataResponse;
import lombok.*;

import java.time.Instant;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConversationMessagesResponse {
    private String conversationId;
    private ConversationItemResponse.ParticipantDto participant;
    private List<MessageItemDto> items;
    private PagedDataResponse.PaginationDto pagination;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class MessageItemDto {
        private String messageId;
        private String text;
        private boolean isFromMe;
        private Instant sentAt;
        private String status;
    }
}
