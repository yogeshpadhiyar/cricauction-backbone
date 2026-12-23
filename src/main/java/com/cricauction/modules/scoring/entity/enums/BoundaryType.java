package com.cricauction.modules.scoring.entity.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum BoundaryType {
    FOUR,
    SIX;

    @JsonCreator
    public static BoundaryType fromString(String value) {
        if (value == null || value.isBlank()) return null;
        return BoundaryType.valueOf(value.trim().toUpperCase());
    }

    @JsonValue
    public String toValue() {
        return this.name();
    }
}
