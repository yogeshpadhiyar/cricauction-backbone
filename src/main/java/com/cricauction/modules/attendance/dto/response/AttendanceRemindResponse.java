package com.cricauction.modules.attendance.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AttendanceRemindResponse {
    private Integer remindedPlayerCount;
}
