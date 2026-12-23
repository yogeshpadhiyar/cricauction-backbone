package com.cricauction.modules.ground.dto.response;

import com.cricauction.modules.social.dto.response.PagedDataResponse;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GroundReviewsListResponse {
    private BigDecimal averageRating;
    private Integer reviewsCount;
    private List<GroundReviewItemResponse> items;
    private PagedDataResponse.PaginationDto pagination;
}
