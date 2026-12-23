package com.cricauction.modules.badges.dto.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SetBadgeShowcaseRequest {
    @NotEmpty(message = "Showcase badge list cannot be empty")
    @Size(max = 3, message = "You can showcase up to 3 badges")
    private List<String> showcasedBadgeIds;
}
