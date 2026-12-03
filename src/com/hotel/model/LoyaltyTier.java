package com.hotel.model;

public enum LoyaltyTier {
    BRONZE(0, 0.00),
    SILVER(500, 0.05),
    GOLD(1500, 0.10),
    PLATINUM(3500, 0.15);

    private final int minPoints;
    private final double discountRate;

    LoyaltyTier(int minPoints, double discountRate) {
        this.minPoints = minPoints;
        this.discountRate = discountRate;
    }

    public int getMinPoints() {
        return minPoints;
    }

    public double getDiscountRate() {
        return discountRate;
    }

    public static LoyaltyTier fromPoints(int points) {
        LoyaltyTier tier = BRONZE;
        for (LoyaltyTier candidate : values()) {
            if (points >= candidate.minPoints) {
                tier = candidate;
            }
        }
        return tier;
    }
}
