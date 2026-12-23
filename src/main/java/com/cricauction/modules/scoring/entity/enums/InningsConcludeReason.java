package com.cricauction.modules.scoring.entity.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum InningsConcludeReason {
    ALL_OUT,
    OVERS_COMPLETED,
    DECLARED;

    @JsonCreator
    public static InningsConcludeReason fromString(String value) {
        if (value == null || value.isBlank()) return null;
        return InningsConcludeReason.valueOf(value.trim().toUpperCase());
    }

    @JsonValue
    public String toValue() {
        return this.name();
    }
}
