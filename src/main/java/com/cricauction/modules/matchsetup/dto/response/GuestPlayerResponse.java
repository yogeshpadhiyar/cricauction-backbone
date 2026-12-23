package com.cricauction.modules.matchsetup.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GuestPlayerResponse {
    private String guestPlayerId;
    private String fullName;
    private Boolean isGuest;
}
