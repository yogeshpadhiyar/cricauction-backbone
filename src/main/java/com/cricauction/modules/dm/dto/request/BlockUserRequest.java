package com.cricauction.modules.dm.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BlockUserRequest {

    @NotBlank(message = "Target user ID is required")
    private String targetUserId;
}
