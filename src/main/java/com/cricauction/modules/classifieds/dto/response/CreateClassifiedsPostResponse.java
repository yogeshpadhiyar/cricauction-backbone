package com.cricauction.modules.classifieds.dto.response;

import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateClassifiedsPostResponse {
    private String postId;
    private String type;
    private String status;
    private LocalDate expiresAt;
}
