package com.cricauction.modules.rainanddls.dto.response;

import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LogInterruptionResponse {
    private Instant interruptedAt;
}
