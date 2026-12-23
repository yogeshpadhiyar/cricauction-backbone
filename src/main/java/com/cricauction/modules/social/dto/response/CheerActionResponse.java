package com.cricauction.modules.social.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CheerActionResponse {
    private String feedId;
    private Boolean hasUserCheered;
    private Integer cheersCount;
}
