package com.cricauction.modules.badges.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ShowcaseUpdateResponse {
    private List<String> showcasedBadges;
}
