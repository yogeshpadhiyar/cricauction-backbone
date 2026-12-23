package com.cricauction.modules.officials.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OfficialDirectoryResponse {
    private List<OfficialItem> items;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OfficialItem {
        private String userId;
        private String name;
        private String type;
        private Double rating;
        private Long matchesOfficiated;
        private String certificationLevel;
        private String city;
    }
}
