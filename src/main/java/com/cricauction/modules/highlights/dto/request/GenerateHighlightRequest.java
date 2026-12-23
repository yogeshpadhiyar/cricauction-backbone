package com.cricauction.modules.highlights.dto.request;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GenerateHighlightRequest {
    private List<String> types;
}
