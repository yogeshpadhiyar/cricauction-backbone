package com.cricauction.modules.matchsetup.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubmitLineupResponse {
    private String matchId;
    private String teamId;
    private Integer playingXiCount;
    private Integer substitutesCount;
    private Boolean isLocked;
}
