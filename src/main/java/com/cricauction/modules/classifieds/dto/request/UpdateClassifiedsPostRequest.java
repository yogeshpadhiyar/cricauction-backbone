package com.cricauction.modules.classifieds.dto.request;

import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateClassifiedsPostRequest {
    private String title;
    private String description;
    private String availability;
    private LocalDate expiresAt;
}
