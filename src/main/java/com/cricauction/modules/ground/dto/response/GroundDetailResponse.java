package com.cricauction.modules.ground.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GroundDetailResponse {
    private String groundId;
    private String name;
    private String address;
    private String city;
    private String state;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private List<String> pitchTypes;
    private List<String> facilities;
    private Integer pitchCount;
    private Integer capacity;
    private String contactName;
    private String contactMobile;
    private BigDecimal pricePerHour;
    private List<String> availableFormats;
    private BigDecimal rating;
    private Integer reviewsCount;
    private List<String> photos;
}
