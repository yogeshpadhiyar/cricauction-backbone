package com.cricauction.modules.classifieds.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RespondClassifiedsRequest {
    @NotBlank(message = "Message text is required")
    @Size(max = 1000, message = "Message cannot exceed 1000 characters")
    private String message;
}
