package com.cricauction.modules.streaming.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StartStreamRequest {
    private String streamType;

    @NotBlank(message = "Stream title is required")
    private String title;
}
