package com.cricauction.modules.classifieds.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateClassifiedsPostRequest {
    @NotBlank(message = "Classifieds type is required")
    private String type;

    @NotBlank(message = "Title is required")
    private String title;

    @NotBlank(message = "Description is required")
    private String description;

    @Builder.Default
    private String city = "Surat";

    @Builder.Default
    private String state = "Gujarat";

    @Builder.Default
    private String format = "T20";

    private String playerRole;
    private String availability;

    @Builder.Default
    private String contactPreference = "IN_APP";

    private LocalDate expiresAt;
}
