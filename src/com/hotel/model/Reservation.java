package com.hotel.model;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

public class Reservation implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String reservationId;
    private final String guestId;
    private int roomNumber;
    private LocalDate checkInDate;
    private LocalDate checkOutDate;
    private int guestCount;
    private ReservationStatus status;
    private final LocalDateTime createdAt;
    private LocalDateTime actualCheckIn;
    private LocalDateTime actualCheckOut;
    private String specialRequests;
    // Pricing terms fixed for this stay. Null in data saved by older versions.
    private Double lockedRate;
    private Double lockedDiscountRate;

    public Reservation(String reservationId, String guestId, int roomNumber,
                       LocalDate checkInDate, LocalDate checkOutDate, int guestCount, String specialRequests) {
        this.reservationId = reservationId;
        this.guestId = guestId;
        this.roomNumber = roomNumber;
        this.checkInDate = checkInDate;
        this.checkOutDate = checkOutDate;
        this.guestCount = guestCount;
        this.status = ReservationStatus.CONFIRMED;
        this.createdAt = LocalDateTime.now();
        this.specialRequests = specialRequests != null ? specialRequests : "";
    }

    /** Fixes the nightly rate and discount; later calls have no effect. */
    public void lockPricing(double nightlyRate, double discountRate) {
        if (lockedRate == null) {
            lockedRate = nightlyRate;
            lockedDiscountRate = discountRate;
        }
    }

    public Double getLockedRate() {
        return lockedRate;
    }

    public Double getLockedDiscountRate() {
        return lockedDiscountRate;
    }

    public long getNights() {
        return Math.max(1, ChronoUnit.DAYS.between(checkInDate, checkOutDate));
    }

    public boolean overlaps(LocalDate start, LocalDate end) {
        return start.isBefore(checkOutDate) && end.isAfter(checkInDate);
    }

    public String getReservationId() {
        return reservationId;
    }

    public String getGuestId() {
        return guestId;
    }

    public int getRoomNumber() {
        return roomNumber;
    }

    public void setRoomNumber(int roomNumber) {
        this.roomNumber = roomNumber;
    }

    public LocalDate getCheckInDate() {
        return checkInDate;
    }

    public void setCheckInDate(LocalDate checkInDate) {
        this.checkInDate = checkInDate;
    }

    public LocalDate getCheckOutDate() {
        return checkOutDate;
    }

    public void setCheckOutDate(LocalDate checkOutDate) {
        this.checkOutDate = checkOutDate;
    }

    public int getGuestCount() {
        return guestCount;
    }

    public void setGuestCount(int guestCount) {
        this.guestCount = guestCount;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public void setStatus(ReservationStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getActualCheckIn() {
        return actualCheckIn;
    }

    public void setActualCheckIn(LocalDateTime actualCheckIn) {
        this.actualCheckIn = actualCheckIn;
    }

    public LocalDateTime getActualCheckOut() {
        return actualCheckOut;
    }

    public void setActualCheckOut(LocalDateTime actualCheckOut) {
        this.actualCheckOut = actualCheckOut;
    }

    public String getSpecialRequests() {
        return specialRequests;
    }

    public void setSpecialRequests(String specialRequests) {
        this.specialRequests = specialRequests;
    }

    @Override
    public String toString() {
        return String.format("%s | Guest: %s | Room: %d | %s -> %s (%d nights) | %s",
                reservationId, guestId, roomNumber, checkInDate, checkOutDate, getNights(), status);
    }
}
