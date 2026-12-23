package com.cricauction.modules.officials.entity.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum OfficialRole {
    MAIN_UMPIRE,
    LEG_UMPIRE,
    THIRD_UMPIRE,
    OFFICIAL_SCORER;

    @JsonCreator
    public static OfficialRole fromString(String value) {
        if (value == null || value.isBlank()) return null;
        return OfficialRole.valueOf(value.trim().toUpperCase());
    }

    @JsonValue
    public String toValue() {
        return this.name();
    }
}
