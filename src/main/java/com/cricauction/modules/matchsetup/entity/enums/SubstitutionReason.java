package com.cricauction.modules.matchsetup.entity.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum SubstitutionReason {
    IMPACT_PLAYER,
    CONCUSSION,
    INJURY,
    TACTICAL;

    @JsonCreator
    public static SubstitutionReason fromString(String value) {
        if (value == null) return null;
        return SubstitutionReason.valueOf(value.trim().toUpperCase());
    }

    @JsonValue
    public String toValue() {
        return this.name();
    }
}
