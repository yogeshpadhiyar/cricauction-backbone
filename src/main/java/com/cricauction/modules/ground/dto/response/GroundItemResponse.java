package com.cricauction.modules.ground.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GroundItemResponse {
    private String groundId;
    private String name;
    private String address;
    private String city;
    private List<String> pitchTypes;
    private List<String> facilities;
    private Integer pitchCount;
    private BigDecimal pricePerHour;
    private BigDecimal rating;
    private Integer reviewsCount;
    private List<String> photos;
    private Double distanceKm;
}
