package com.cricauction.modules.classifieds.dto.request;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BoostClassifiedsRequest {
    @Builder.Default
    private Integer durationDays = 7;
    @Builder.Default
    private String targetScope = "city";
}
