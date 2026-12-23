package com.cricauction.modules.analytics.dto.response;

import lombok.*;

import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PitchMapResponse {
    private String bowlerId;
    private String bowlerName;
    private Integer totalDeliveries;
    private Map<String, Integer> lengths;
    private Map<String, Integer> lines;
}
