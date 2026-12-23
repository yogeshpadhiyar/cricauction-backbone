package com.cricauction.modules.matchsetup.entity.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum TossDecision {
    BAT,
    BOWL;

    @JsonCreator
    public static TossDecision fromString(String value) {
        if (value == null) return null;
        return TossDecision.valueOf(value.trim().toUpperCase());
    }

    @JsonValue
    public String toValue() {
        return this.name();
    }
}
