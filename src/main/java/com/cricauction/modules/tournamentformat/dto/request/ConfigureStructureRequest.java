package com.cricauction.modules.tournamentformat.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.List;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConfigureStructureRequest {
    @NotBlank(message = "Format is required (GROUPS_AND_IPL_PLAYOFFS, DOUBLE_ELIMINATION, SUPER_EIGHT)")
    private String format;

    @NotNull(message = "Groups list is required")
    private List<GroupDefinition> groups;

    private Map<String, Object> progression;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class GroupDefinition {
        private String name;
        private List<Long> teamIds;
    }
}
