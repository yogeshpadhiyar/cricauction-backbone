package com.cricauction.modules.badges.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EvaluateBadgeRequest {
    @NotBlank(message = "User ID is required")
    private String userId;

    @NotBlank(message = "Event type is required")
    private String event;

    private Map<String, Object> context;
}
