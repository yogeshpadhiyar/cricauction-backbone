package com.cricauction.modules.dm.dto.response;

import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SendMessageResponse {
    private String messageId;
    private String conversationId;
    private String text;
    private Instant sentAt;
    private String status;
}
