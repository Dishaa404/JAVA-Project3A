package com.hotel.service;

import com.hotel.exception.EntityNotFoundException;
import com.hotel.exception.InvalidOperationException;
import com.hotel.model.*;
import com.hotel.repository.DataStore;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class BillingService {
    public static final double TAX_RATE = 0.12; // 12% hospitality GST
    public static final double WEEKEND_MULTIPLIER = 1.15;

    private final DataStore store;
    private final GuestService guestService;
    private final RoomService roomService;

    public BillingService(DataStore store, GuestService guestService, RoomService roomService) {
        this.store = store;
        this.guestService = guestService;
        this.roomService = roomService;
    }

    public ServiceCharge addServiceCharge(String reservationId, ServiceCategory category,
                                          String description, double unitPrice, int quantity) {
        Reservation res = getReservationOrThrow(reservationId);
        if (res.getStatus() == ReservationStatus.CANCELLED || res.getStatus() == ReservationStatus.CHECKED_OUT) {
            throw new InvalidOperationException("Cannot add charges to a " + res.getStatus() + " reservation.");
        }
        if (!Double.isFinite(unitPrice) || unitPrice <= 0 || quantity <= 0) {
            throw new InvalidOperationException("Unit price and quantity must be positive.");
        }
        String id = store.nextChargeId();
        ServiceCharge charge = new ServiceCharge(id, reservationId, category, description, unitPrice, quantity);
        store.getServiceCharges().put(id, charge);
        return charge;
    }

    public List<ServiceCharge> getChargesForReservation(String reservationId) {
        return store.getServiceCharges().values().stream()
                .filter(c -> c.getReservationId().equals(reservationId))
                .sorted(Comparator.comparing(ServiceCharge::getChargedAt))
                .collect(Collectors.toList());
    }

    public double calculateRoomCharges(Reservation res, Room room) {
        double nightlyRate = res.getLockedRate() != null ? res.getLockedRate() : room.getNightlyRate();
        double total = 0.0;
        LocalDate date = res.getCheckInDate();
        while (date.isBefore(res.getCheckOutDate())) {
            DayOfWeek dow = date.getDayOfWeek();
            boolean isWeekend = (dow == DayOfWeek.FRIDAY || dow == DayOfWeek.SATURDAY);
            total += nightlyRate * (isWeekend ? WEEKEND_MULTIPLIER : 1.0);
            date = date.plusDays(1);
        }
        return round2(total);
    }

    public Invoice generateOrUpdateInvoice(String reservationId) {
        Reservation res = getReservationOrThrow(reservationId);
        Guest guest = guestService.getGuest(res.getGuestId());
        Room room = roomService.getRoom(res.getRoomNumber());

        Invoice invoice = findInvoiceByReservation(reservationId);
        if (invoice == null) {
            invoice = new Invoice(store.nextInvoiceId(), reservationId);
            store.getInvoices().put(invoice.getInvoiceId(), invoice);
        }

        double serviceTotal = round2(getChargesForReservation(reservationId).stream()
                .mapToDouble(ServiceCharge::getTotal)
                .sum());

        if (res.getStatus() == ReservationStatus.CANCELLED) {
            double subtotal = invoice.getCancellationFee() + serviceTotal;
            double tax = round2(subtotal * TAX_RATE);
            invoice.setRoomCharges(0.0);
            invoice.setServiceCharges(serviceTotal);
            invoice.setLoyaltyDiscount(0.0);
            invoice.setTaxAmount(tax);
            invoice.setTotalAmount(round2(subtotal + tax));
            return invoice;
        }

        res.lockPricing(room.getNightlyRate(), guest.getLoyaltyTier().getDiscountRate());
        double roomCharges = calculateRoomCharges(res, room);
        double discount = round2(roomCharges * res.getLockedDiscountRate());
        double taxableSubtotal = Math.max(0.0, roomCharges - discount + serviceTotal);
        double tax = round2(taxableSubtotal * TAX_RATE);
        double total = round2(taxableSubtotal + tax);

        invoice.setRoomCharges(roomCharges);
        invoice.setServiceCharges(serviceTotal);
        invoice.setLoyaltyDiscount(discount);
        invoice.setTaxAmount(tax);
        invoice.setTotalAmount(total);
        return invoice;
    }

    public Invoice findInvoiceByReservation(String reservationId) {
        return store.getInvoices().values().stream()
                .filter(inv -> inv.getReservationId().equals(reservationId))
                .findFirst()
                .orElse(null);
    }

    public Invoice getInvoice(String invoiceId) {
        Invoice inv = store.getInvoices().get(invoiceId);
        if (inv == null) {
            throw new EntityNotFoundException("Invoice " + invoiceId + " not found.");
        }
        return inv;
    }

    public Payment recordPayment(String invoiceId, double amount, PaymentMethod method, String reference) {
        Invoice invoice = getInvoice(invoiceId);
        if (!Double.isFinite(amount) || round2(amount) <= 0) {
            throw new InvalidOperationException("Payment amount must be positive.");
        }
        double balance = invoice.getBalanceDue();
        if (balance <= 0.01) {
            throw new InvalidOperationException("Invoice " + invoiceId + " is already fully settled.");
        }
        if (amount > balance + 0.01) {
            throw new InvalidOperationException(String.format("Payment ($%.2f) exceeds balance due ($%.2f).", amount, balance));
        }

        String payId = store.nextPaymentId();
        Payment payment = new Payment(payId, invoiceId, round2(amount), method, reference);
        store.getPayments().put(payId, payment);
        invoice.addPayment(round2(amount));

        Reservation res = getReservationOrThrow(invoice.getReservationId());
        guestService.awardPointsForSpend(res.getGuestId(), amount);
        return payment;
    }

    public List<Payment> getPaymentsForInvoice(String invoiceId) {
        return store.getPayments().values().stream()
                .filter(p -> p.getInvoiceId().equals(invoiceId))
                .sorted(Comparator.comparing(Payment::getPaidAt))
                .collect(Collectors.toList());
    }

    private Reservation getReservationOrThrow(String reservationId) {
        Reservation res = store.getReservations().get(reservationId);
        if (res == null) {
            throw new EntityNotFoundException("Reservation " + reservationId + " not found.");
        }
        return res;
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
