package com.hotel.model;

import java.io.Serializable;
import java.time.LocalDateTime;

public class ServiceCharge implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String chargeId;
    private final String reservationId;
    private final ServiceCategory category;
    private final String description;
    private final double unitPrice;
    private final int quantity;
    private final LocalDateTime chargedAt;

    public ServiceCharge(String chargeId, String reservationId, ServiceCategory category,
                         String description, double unitPrice, int quantity) {
        this.chargeId = chargeId;
        this.reservationId = reservationId;
        this.category = category;
        this.description = description;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
        this.chargedAt = LocalDateTime.now();
    }

    public double getTotal() {
        return unitPrice * quantity;
    }

    public String getChargeId() {
        return chargeId;
    }

    public String getReservationId() {
        return reservationId;
    }

    public ServiceCategory getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public int getQuantity() {
        return quantity;
    }

    public LocalDateTime getChargedAt() {
        return chargedAt;
    }
}
