package com.cricauction.modules.officials.entity.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum OfficialType {
    UMPIRE,
    SCORER;

    @JsonCreator
    public static OfficialType fromString(String value) {
        if (value == null || value.isBlank()) return null;
        return OfficialType.valueOf(value.trim().toUpperCase());
    }

    @JsonValue
    public String toValue() {
        return this.name();
    }
}
