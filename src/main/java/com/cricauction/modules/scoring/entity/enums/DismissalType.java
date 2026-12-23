package com.cricauction.modules.scoring.entity.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum DismissalType {
    BOWLED,
    CAUGHT,
    LBW,
    RUN_OUT,
    STUMPED,
    HIT_WICKET,
    OBSTRUCTING_FIELD,
    TIMED_OUT,
    RETIRED_OUT,
    RETIRED_HURT;

    @JsonCreator
    public static DismissalType fromString(String value) {
        if (value == null || value.isBlank()) return null;
        return DismissalType.valueOf(value.trim().toUpperCase());
    }

    @JsonValue
    public String toValue() {
        return this.name();
    }
}
