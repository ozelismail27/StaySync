package com.staysync.domain.enums;

public enum RoomType {
    STANDARD("Standard", 1),
    DELUXE("Deluxe", 2),
    SUITE("Suite", 3);

    private final String displayName;
    private final int tier;

    RoomType(String displayName, int tier) {
        this.displayName = displayName;
        this.tier = tier;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getTier() {
        return tier;
    }
}
