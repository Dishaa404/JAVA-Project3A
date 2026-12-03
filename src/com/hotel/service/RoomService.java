package com.hotel.service;

import com.hotel.exception.EntityNotFoundException;
import com.hotel.exception.InvalidOperationException;
import com.hotel.model.*;
import com.hotel.repository.DataStore;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class RoomService {
    private final DataStore store;

    public RoomService(DataStore store) {
        this.store = store;
    }

    public Room addRoom(int roomNumber, int floor, RoomType type, double customRate, List<String> amenities) {
        if (store.getRooms().containsKey(roomNumber)) {
            throw new InvalidOperationException("Room " + roomNumber + " already exists.");
        }
        if (!Double.isFinite(customRate)) {
            throw new InvalidOperationException("Rate must be a valid number.");
        }
        Room room = new Room(roomNumber, floor, type, customRate, amenities);
        store.getRooms().put(roomNumber, room);
        return room;
    }

    public Room getRoom(int roomNumber) {
        Room room = store.getRooms().get(roomNumber);
        if (room == null) {
            throw new EntityNotFoundException("Room " + roomNumber + " not found.");
        }
        return room;
    }

    public List<Room> getAllRooms() {
        return store.getRooms().values().stream()
                .sorted(Comparator.comparingInt(Room::getRoomNumber))
                .collect(Collectors.toList());
    }

    public List<Room> getRoomsByStatus(RoomStatus status) {
        return getAllRooms().stream()
                .filter(r -> r.getStatus() == status)
                .collect(Collectors.toList());
    }

    public List<Room> findAvailableRooms(LocalDate checkIn, LocalDate checkOut, RoomType typeFilter, int minCapacity) {
        if (!checkOut.isAfter(checkIn)) {
            throw new InvalidOperationException("Check-out date must be after check-in date.");
        }
        return getAllRooms().stream()
                .filter(room -> room.getStatus() != RoomStatus.MAINTENANCE)
                .filter(room -> typeFilter == null || room.getType() == typeFilter)
                .filter(room -> room.getType().getMaxOccupancy() >= minCapacity)
                .filter(room -> isRoomAvailableForDates(room.getRoomNumber(), checkIn, checkOut, null))
                .collect(Collectors.toList());
    }

    public boolean isRoomAvailableForDates(int roomNumber, LocalDate checkIn, LocalDate checkOut, String excludeReservationId) {
        Room room = getRoom(roomNumber);
        if (room.getStatus() == RoomStatus.MAINTENANCE) {
            return false;
        }
        for (Reservation res : store.getReservations().values()) {
            if (excludeReservationId != null && excludeReservationId.equals(res.getReservationId())) {
                continue;
            }
            if (res.getRoomNumber() == roomNumber
                    && (res.getStatus() == ReservationStatus.CONFIRMED || res.getStatus() == ReservationStatus.CHECKED_IN)
                    && (res.overlaps(checkIn, checkOut) || overstayOverlaps(res, checkIn, checkOut))) {
                return false;
            }
        }
        return true;
    }

    /** A guest who has not left after their check-out date still holds the room today. */
    private boolean overstayOverlaps(Reservation res, LocalDate checkIn, LocalDate checkOut) {
        LocalDate today = LocalDate.now();
        return res.getStatus() == ReservationStatus.CHECKED_IN
                && res.getCheckOutDate().isBefore(today)
                && !checkIn.isAfter(today)
                && checkOut.isAfter(res.getCheckInDate());
    }

    /** Switches a free room between AVAILABLE and RESERVED based on today's bookings. */
    public void refreshReservedStatus(int roomNumber) {
        Room room = getRoom(roomNumber);
        if (room.getStatus() != RoomStatus.AVAILABLE && room.getStatus() != RoomStatus.RESERVED) {
            return;
        }
        LocalDate today = LocalDate.now();
        boolean dueNow = store.getReservations().values().stream()
                .anyMatch(r -> r.getRoomNumber() == roomNumber
                        && r.getStatus() == ReservationStatus.CONFIRMED
                        && !r.getCheckInDate().isAfter(today)
                        && r.getCheckOutDate().isAfter(today));
        room.setStatus(dueNow ? RoomStatus.RESERVED : RoomStatus.AVAILABLE);
    }

    public void updateRoomStatus(int roomNumber, RoomStatus status) {
        Room room = getRoom(roomNumber);
        room.setStatus(status);
    }

    public void updateRoomRate(int roomNumber, double newRate) {
        if (!Double.isFinite(newRate) || newRate <= 0) {
            throw new InvalidOperationException("Rate must be positive.");
        }
        getRoom(roomNumber).setNightlyRate(newRate);
    }
}
