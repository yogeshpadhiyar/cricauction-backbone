package com.cricauction.modules.badges.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AwardsResponse {
    private String period;
    private String scope;
    private String city;
    private List<AwardCategoryDto> awards;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AwardCategoryDto {
        private String category;
        private AwardWinnerDto winner;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AwardWinnerDto {
        private String userId;
        private String name;
        private String photo;
        private String value;
        private Integer mvpPoints;
    }
}
