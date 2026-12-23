package com.cricauction.modules.ground.dto.response;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateGroundReviewResponse {
    private String reviewId;
    private Integer rating;
    private BigDecimal newAverageRating;
}
