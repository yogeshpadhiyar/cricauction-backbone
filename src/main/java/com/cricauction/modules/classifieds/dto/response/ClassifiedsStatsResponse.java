package com.cricauction.modules.classifieds.dto.response;

import lombok.*;

import java.util.List;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClassifiedsStatsResponse {
    private Long totalActivePosts;
    private Map<String, Long> byType;
    private List<String> topCities;
    private Long postsThisWeek;
}
