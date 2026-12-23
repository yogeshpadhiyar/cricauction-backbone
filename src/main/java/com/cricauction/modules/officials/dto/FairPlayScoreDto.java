package com.cricauction.modules.officials.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FairPlayScoreDto {
    private String teamId;
    private Double score;
    private String comments;
}
