package com.cricauction.modules.classifieds.dto.response;

import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BoostClassifiedsResponse {
    private String postId;
    private LocalDate boostedUntil;
    private Boolean isFeatured;
}
