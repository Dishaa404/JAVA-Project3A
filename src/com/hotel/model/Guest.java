package com.hotel.model;

import java.io.Serializable;
import java.time.LocalDateTime;

public class Guest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String guestId;
    private String fullName;
    private String phone;
    private String email;
    private String idDocumentType;
    private String idDocumentNumber;
    private int loyaltyPoints;
    private String preferences;
    private final LocalDateTime registeredAt;

    public Guest(String guestId, String fullName, String phone, String email,
                 String idDocumentType, String idDocumentNumber, String preferences) {
        this.guestId = guestId;
        this.fullName = fullName;
        this.phone = phone;
        this.email = email;
        this.idDocumentType = idDocumentType;
        this.idDocumentNumber = idDocumentNumber;
        this.loyaltyPoints = 0;
        this.preferences = preferences != null ? preferences : "";
        this.registeredAt = LocalDateTime.now();
    }

    public String getGuestId() {
        return guestId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getIdDocumentType() {
        return idDocumentType;
    }

    public String getIdDocumentNumber() {
        return idDocumentNumber;
    }

    public int getLoyaltyPoints() {
        return loyaltyPoints;
    }

    public void addLoyaltyPoints(int points) {
        if (points > 0) {
            this.loyaltyPoints += points;
        }
    }

    public LoyaltyTier getLoyaltyTier() {
        return LoyaltyTier.fromPoints(loyaltyPoints);
    }

    public String getPreferences() {
        return preferences;
    }

    public void setPreferences(String preferences) {
        this.preferences = preferences;
    }

    public LocalDateTime getRegisteredAt() {
        return registeredAt;
    }

    @Override
    public String toString() {
        return String.format("%s | %s | %s | Tier: %s (%d pts)",
                guestId, fullName, phone, getLoyaltyTier(), loyaltyPoints);
    }
}
