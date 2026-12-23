package com.cricauction.modules.matchsetup.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PowerplayOverRuleDto {
    private String type;
    private Integer fromOver;
    private Integer toOver;
}
