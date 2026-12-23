package com.cricauction.modules.dm.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SendMessageRequest {

    @NotBlank(message = "Recipient user ID is required")
    private String recipientUserId;

    @NotBlank(message = "Message text is required")
    private String text;

    private String attachmentType;
    private String attachmentUrl;
}
