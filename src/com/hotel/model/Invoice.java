package com.hotel.model;

import java.io.Serializable;
import java.time.LocalDateTime;

public class Invoice implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String invoiceId;
    private final String reservationId;
    private double roomCharges;
    private double serviceCharges;
    private double loyaltyDiscount;
    private double cancellationFee;
    private double taxAmount;
    private double totalAmount;
    private double paidAmount;
    private final LocalDateTime issuedAt;

    public Invoice(String invoiceId, String reservationId) {
        this.invoiceId = invoiceId;
        this.reservationId = reservationId;
        this.issuedAt = LocalDateTime.now();
    }

    public double getBalanceDue() {
        return Math.max(0.0, Math.round((totalAmount - paidAmount) * 100.0) / 100.0);
    }

    /** Amount paid above the total, owed back to the guest. */
    public double getCreditDue() {
        return Math.max(0.0, Math.round((paidAmount - totalAmount) * 100.0) / 100.0);
    }

    public boolean isSettled() {
        return getBalanceDue() <= 0.01;
    }

    public String getInvoiceId() {
        return invoiceId;
    }

    public String getReservationId() {
        return reservationId;
    }

    public double getRoomCharges() {
        return roomCharges;
    }

    public void setRoomCharges(double roomCharges) {
        this.roomCharges = roomCharges;
    }

    public double getServiceCharges() {
        return serviceCharges;
    }

    public void setServiceCharges(double serviceCharges) {
        this.serviceCharges = serviceCharges;
    }

    public double getLoyaltyDiscount() {
        return loyaltyDiscount;
    }

    public void setLoyaltyDiscount(double loyaltyDiscount) {
        this.loyaltyDiscount = loyaltyDiscount;
    }

    public double getCancellationFee() {
        return cancellationFee;
    }

    public void setCancellationFee(double cancellationFee) {
        this.cancellationFee = cancellationFee;
    }

    public double getTaxAmount() {
        return taxAmount;
    }

    public void setTaxAmount(double taxAmount) {
        this.taxAmount = taxAmount;
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(double totalAmount) {
        this.totalAmount = totalAmount;
    }

    public double getPaidAmount() {
        return paidAmount;
    }

    public void addPayment(double amount) {
        this.paidAmount = Math.round((this.paidAmount + amount) * 100.0) / 100.0;
    }

    public LocalDateTime getIssuedAt() {
        return issuedAt;
    }
}
