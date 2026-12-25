package com.staysync.domain.enums;

public enum PricingRuleType {
    SEASONAL("Seasonal Rule"),
    WEEKEND("Weekend (Fri-Sat)"),
    LONG_STAY("Long Stay Rule"),
    EARLY_LATE_BOOKING("Early / Last-Minute Booking");

    private final String displayName;

    PricingRuleType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
