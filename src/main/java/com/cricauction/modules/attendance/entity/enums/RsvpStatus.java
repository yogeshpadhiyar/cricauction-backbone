package com.cricauction.modules.attendance.entity.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum RsvpStatus {
    AVAILABLE,
    UNAVAILABLE,
    TENTATIVE,
    PENDING;

    @JsonCreator
    public static RsvpStatus fromString(String value) {
        if (value == null || value.isBlank()) return PENDING;
        return RsvpStatus.valueOf(value.trim().toUpperCase());
    }

    @JsonValue
    public String toValue() {
        return this.name();
    }
}
