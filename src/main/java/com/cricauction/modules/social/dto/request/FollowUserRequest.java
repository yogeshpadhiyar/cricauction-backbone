package com.cricauction.modules.social.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FollowUserRequest {
    @NotBlank(message = "Target user ID is required")
    private String targetUserId;
}
