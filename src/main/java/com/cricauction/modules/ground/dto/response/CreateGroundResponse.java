package com.cricauction.modules.ground.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateGroundResponse {
    private String groundId;
    private String name;
    private String status;
}
