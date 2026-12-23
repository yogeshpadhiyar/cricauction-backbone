package com.cricauction.modules.matchsetup.entity.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum TossCall {
    HEADS,
    TAILS;

    @JsonCreator
    public static TossCall fromString(String value) {
        if (value == null) return null;
        return TossCall.valueOf(value.trim().toUpperCase());
    }

    @JsonValue
    public String toValue() {
        return this.name();
    }
}
