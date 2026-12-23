package com.cricauction.modules.rainanddls.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LogInterruptionRequest {
    @Builder.Default
    private String reason = "RAIN";

    @NotNull(message = "Interrupted at over is required")
    @Min(value = 0, message = "Over cannot be negative")
    private Double interruptedAtOver;

    @NotNull(message = "Innings number is required")
    @Min(value = 1, message = "Innings must be at least 1")
    private Integer inningsNumber;
}
