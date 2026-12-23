package com.cricauction.modules.matchsetup.entity.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum PowerplayType {
    MANDATORY,
    BATTING,
    BOWLING;

    @JsonCreator
    public static PowerplayType fromString(String value) {
        if (value == null) return null;
        return PowerplayType.valueOf(value.trim().toUpperCase());
    }

    @JsonValue
    public String toValue() {
        return this.name();
    }
}
