package com.cricauction.modules.tournamentformat.dto.request;

import jakarta.validation.constraints.NotEmpty;
import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TieBreakerRulesRequest {
    @NotEmpty(message = "Priority order list is required")
    private List<String> priorityOrder;
}
