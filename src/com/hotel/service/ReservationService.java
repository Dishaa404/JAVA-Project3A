package com.hotel.service;

import com.hotel.exception.EntityNotFoundException;
import com.hotel.exception.InvalidOperationException;
import com.hotel.exception.RoomNotAvailableException;
import com.hotel.model.*;
import com.hotel.repository.DataStore;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class ReservationService {
    private final DataStore store;
    private final RoomService roomService;
    private final GuestService guestService;
    private final BillingService billingService;
    private final HousekeepingService housekeepingService;

    public ReservationService(DataStore store, RoomService roomService, GuestService guestService,
                              BillingService billingService, HousekeepingService housekeepingService) {
        this.store = store;
        this.roomService = roomService;
        this.guestService = guestService;
        this.billingService = billingService;
        this.housekeepingService = housekeepingService;
    }

    public Reservation createReservation(String guestId, int roomNumber, LocalDate checkIn,
                                         LocalDate checkOut, int guestCount, String specialRequests) {
        Guest guest = guestService.getGuest(guestId); // validate guest
        Room room = roomService.getRoom(roomNumber);

        if (!checkOut.isAfter(checkIn)) {
            throw new InvalidOperationException("Check-out date must be after check-in date.");
        }
        if (checkIn.isBefore(LocalDate.now())) {
            throw new InvalidOperationException("Check-in date cannot be in the past.");
        }
        if (guestCount <= 0 || guestCount > room.getType().getMaxOccupancy()) {
            throw new InvalidOperationException("Guest count (" + guestCount + ") exceeds room max occupancy ("
                    + room.getType().getMaxOccupancy() + ").");
        }
        if (!roomService.isRoomAvailableForDates(roomNumber, checkIn, checkOut, null)) {
            throw new RoomNotAvailableException("Room " + roomNumber + " is not available for " + checkIn + " to " + checkOut);
        }

        String id = store.nextReservationId();
        Reservation res = new Reservation(id, guestId, roomNumber, checkIn, checkOut, guestCount, specialRequests);
        res.lockPricing(room.getNightlyRate(), guest.getLoyaltyTier().getDiscountRate());
        store.getReservations().put(id, res);
        roomService.refreshReservedStatus(roomNumber);
        return res;
    }

    public Reservation getReservation(String reservationId) {
        Reservation res = store.getReservations().get(reservationId);
        if (res == null) {
            throw new EntityNotFoundException("Reservation " + reservationId + " not found.");
        }
        return res;
    }

    public List<Reservation> getAllReservations() {
        return store.getReservations().values().stream()
                .sorted(Comparator.comparing(Reservation::getCheckInDate).thenComparing(Reservation::getReservationId))
                .collect(Collectors.toList());
    }

    public void modifyDates(String reservationId, LocalDate newCheckIn, LocalDate newCheckOut) {
        Reservation res = getReservation(reservationId);
        if (res.getStatus() != ReservationStatus.CONFIRMED && res.getStatus() != ReservationStatus.CHECKED_IN) {
            throw new InvalidOperationException("Cannot modify dates for a " + res.getStatus() + " reservation.");
        }
        if (!newCheckOut.isAfter(newCheckIn)) {
            throw new InvalidOperationException("Check-out date must be after check-in date.");
        }
        LocalDate today = LocalDate.now();
        boolean checkInChanged = !newCheckIn.equals(res.getCheckInDate());
        if (res.getStatus() == ReservationStatus.CHECKED_IN) {
            if (checkInChanged) {
                throw new InvalidOperationException("Check-in date cannot change after the guest has checked in.");
            }
            if (newCheckOut.isBefore(today)) {
                throw new InvalidOperationException("Check-out date cannot be in the past.");
            }
        } else if (checkInChanged && newCheckIn.isBefore(today)) {
            throw new InvalidOperationException("Check-in date cannot be in the past.");
        }
        if (!roomService.isRoomAvailableForDates(res.getRoomNumber(), newCheckIn, newCheckOut, reservationId)) {
            throw new RoomNotAvailableException("Room " + res.getRoomNumber() + " has a conflict for the new dates.");
        }
        res.setCheckInDate(newCheckIn);
        res.setCheckOutDate(newCheckOut);
        roomService.refreshReservedStatus(res.getRoomNumber());
    }

    public Invoice cancelReservation(String reservationId) {
        Reservation res = getReservation(reservationId);
        if (res.getStatus() != ReservationStatus.CONFIRMED) {
            throw new InvalidOperationException("Only CONFIRMED reservations can be cancelled (current: " + res.getStatus() + ").");
        }
        res.setStatus(ReservationStatus.CANCELLED);

        Room room = roomService.getRoom(res.getRoomNumber());
        roomService.refreshReservedStatus(room.getRoomNumber());

        // Late cancellation policy: 50% of 1 night if cancelled on or after check-in date
        double fee = !LocalDate.now().isBefore(res.getCheckInDate())
                ? Math.round(room.getNightlyRate() * 0.50 * 100.0) / 100.0
                : 0.0;

        Invoice invoice = billingService.findInvoiceByReservation(reservationId);
        if (invoice == null) {
            invoice = new Invoice(store.nextInvoiceId(), reservationId);
            store.getInvoices().put(invoice.getInvoiceId(), invoice);
        }
        invoice.setCancellationFee(fee);
        return billingService.generateOrUpdateInvoice(reservationId);
    }

    public void checkIn(String reservationId) {
        Reservation res = getReservation(reservationId);
        if (res.getStatus() != ReservationStatus.CONFIRMED) {
            throw new InvalidOperationException("Only CONFIRMED reservations can be checked in.");
        }
        LocalDate today = LocalDate.now();
        if (today.isBefore(res.getCheckInDate()) || !today.isBefore(res.getCheckOutDate())) {
            throw new InvalidOperationException("Check-in is only allowed during the booked stay ("
                    + res.getCheckInDate() + " to " + res.getCheckOutDate() + ").");
        }
        Room room = roomService.getRoom(res.getRoomNumber());
        if (room.getStatus() == RoomStatus.OCCUPIED || room.getStatus() == RoomStatus.MAINTENANCE
                || room.getStatus() == RoomStatus.CLEANING) {
            throw new RoomNotAvailableException("Room " + room.getRoomNumber() + " is currently " + room.getStatus());
        }
        res.setStatus(ReservationStatus.CHECKED_IN);
        res.setActualCheckIn(LocalDateTime.now());
        room.setStatus(RoomStatus.OCCUPIED);
    }

    public Invoice checkOut(String reservationId) {
        Reservation res = getReservation(reservationId);
        if (res.getStatus() != ReservationStatus.CHECKED_IN) {
            throw new InvalidOperationException("Only CHECKED_IN reservations can be checked out.");
        }
        res.setStatus(ReservationStatus.CHECKED_OUT);
        res.setActualCheckOut(LocalDateTime.now());

        Room room = roomService.getRoom(res.getRoomNumber());
        room.setStatus(RoomStatus.CLEANING);
        housekeepingService.createTask(
                room.getRoomNumber(),
                "Turnover Cleaning",
                HousekeepingTask.Priority.HIGH,
                "Post-checkout cleaning for " + res.getReservationId()
        );

        return billingService.generateOrUpdateInvoice(reservationId);
    }
}
