package com.cricauction.modules.scoring.entity.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum DismissedRole {
    STRIKER,
    NON_STRIKER;

    @JsonCreator
    public static DismissedRole fromString(String value) {
        if (value == null || value.isBlank()) return null;
        return DismissedRole.valueOf(value.trim().toUpperCase());
    }

    @JsonValue
    public String toValue() {
        return this.name();
    }
}
