package com.cricauction.modules.discovery.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NearbyPlayerResponse {
    private String userId;
    private String name;
    private String photo;
    private String city;
    private Double distanceKm;
    private String playingRole;
    private Integer mvpPoints;
    private boolean isFollowing;
}
