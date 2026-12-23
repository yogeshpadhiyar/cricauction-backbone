package com.cricauction.modules.attendance.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExportAttendanceResponse {
    private String formattedText;
}
