package com.cricauction.modules.officials.entity.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum GroundRating {
    POOR,
    AVERAGE,
    GOOD,
    EXCELLENT;

    @JsonCreator
    public static GroundRating fromString(String value) {
        if (value == null || value.isBlank()) return null;
        return GroundRating.valueOf(value.trim().toUpperCase());
    }

    @JsonValue
    public String toValue() {
        return this.name();
    }
}
