package com.cricauction.modules.scoring.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AddCommentaryNoteRequest {
    @NotBlank(message = "Commentary text is required")
    private String commentaryText;

    @Builder.Default
    private Boolean isMilestone = false;
}
