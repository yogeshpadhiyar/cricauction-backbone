package com.cricauction.modules.scoring.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DismissalDto {
    private String type; // BOWLED, CAUGHT, LBW, RUN_OUT, etc.
    private String dismissedPlayerId;
    private String dismissedRole; // STRIKER, NON_STRIKER
    private String primaryFielderId;
    private String secondaryFielderId;
    @Builder.Default
    private Boolean isDirectHit = false;
    @Builder.Default
    private Integer runsCompletedBeforeOut = 0;
}
