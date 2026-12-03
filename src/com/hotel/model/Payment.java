package com.hotel.model;

import java.io.Serializable;
import java.time.LocalDateTime;

public class Payment implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String paymentId;
    private final String invoiceId;
    private final double amount;
    private final PaymentMethod method;
    private final String referenceNumber;
    private final LocalDateTime paidAt;

    public Payment(String paymentId, String invoiceId, double amount, PaymentMethod method, String referenceNumber) {
        this.paymentId = paymentId;
        this.invoiceId = invoiceId;
        this.amount = amount;
        this.method = method;
        this.referenceNumber = referenceNumber != null ? referenceNumber : "";
        this.paidAt = LocalDateTime.now();
    }

    public String getPaymentId() {
        return paymentId;
    }

    public String getInvoiceId() {
        return invoiceId;
    }

    public double getAmount() {
        return amount;
    }

    public PaymentMethod getMethod() {
        return method;
    }

    public String getReferenceNumber() {
        return referenceNumber;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }
}
