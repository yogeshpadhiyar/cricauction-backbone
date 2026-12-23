package com.cricauction.modules.dm.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UnreadBadgeResponse {
    private long unreadConversations;
    private long totalUnreadMessages;
}
