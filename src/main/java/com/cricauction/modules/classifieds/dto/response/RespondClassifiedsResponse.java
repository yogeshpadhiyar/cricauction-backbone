package com.cricauction.modules.classifieds.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RespondClassifiedsResponse {
    private String responseId;
    private String postId;
    private String status;
}
