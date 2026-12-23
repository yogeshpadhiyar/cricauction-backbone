package com.cricauction.modules.analytics.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PartnershipsAnalyticsResponse {
    private List<PartnershipDetail> partnerships;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PartnershipDetail {
        private Integer wicketNumber;
        private Integer runs;
        private Integer balls;
        private PlayerShare player1;
        private PlayerShare player2;
        private Integer extras;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PlayerShare {
        private String name;
        private Integer runs;
        private Integer balls;
    }
}
