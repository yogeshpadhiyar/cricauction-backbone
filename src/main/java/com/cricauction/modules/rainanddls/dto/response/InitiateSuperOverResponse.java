package com.cricauction.modules.rainanddls.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InitiateSuperOverResponse {
    private String superOverId;
    private Integer maxWickets;
    private Double maxOvers;
}
