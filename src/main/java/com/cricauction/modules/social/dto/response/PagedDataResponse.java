package com.cricauction.modules.social.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PagedDataResponse<T> {
    private List<T> items;
    private PaginationDto pagination;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PaginationDto {
        private int page;
        private int limit;
        private long total;
        private int totalPages;
        private boolean hasNext;
    }
}
