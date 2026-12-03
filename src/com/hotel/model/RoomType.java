package com.hotel.model;

public enum RoomType {
    STANDARD("Standard Room", 120.00, 2),
    DELUXE("Deluxe Room", 190.00, 3),
    SUITE("Junior Suite", 320.00, 4),
    EXECUTIVE_SUITE("Executive Suite", 480.00, 4),
    PENTHOUSE("Presidential Penthouse", 850.00, 6);

    private final String displayName;
    private final double defaultRate;
    private final int maxOccupancy;

    RoomType(String displayName, double defaultRate, int maxOccupancy) {
        this.displayName = displayName;
        this.defaultRate = defaultRate;
        this.maxOccupancy = maxOccupancy;
    }

    public String getDisplayName() {
        return displayName;
    }

    public double getDefaultRate() {
        return defaultRate;
    }

    public int getMaxOccupancy() {
        return maxOccupancy;
    }
}
