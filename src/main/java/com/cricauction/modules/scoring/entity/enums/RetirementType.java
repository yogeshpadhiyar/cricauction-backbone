package com.cricauction.modules.scoring.entity.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum RetirementType {
    RETIRED_HURT,
    RETIRED_OUT;

    @JsonCreator
    public static RetirementType fromString(String value) {
        if (value == null || value.isBlank()) return null;
        return RetirementType.valueOf(value.trim().toUpperCase());
    }

    @JsonValue
    public String toValue() {
        return this.name();
    }
}
