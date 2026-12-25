package com.staysync.domain.enums;

public enum AdjustmentType {
    MULTIPLIER("Multiplier (e.g. 1.25x)"),
    PERCENTAGE("Percentage (e.g. +20% / -10%)"),
    FIXED_AMOUNT("Fixed Amount (e.g. +50.00)");

    private final String displayName;

    AdjustmentType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
