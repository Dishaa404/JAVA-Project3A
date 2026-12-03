package com.hotel.service;

import com.hotel.model.*;
import com.hotel.repository.DataStore;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

public class ReportService {
    private final DataStore store;

    public ReportService(DataStore store) {
        this.store = store;
    }

    public Map<RoomStatus, Long> getRoomStatusCounts() {
        Map<RoomStatus, Long> counts = new EnumMap<>(RoomStatus.class);
        for (RoomStatus s : RoomStatus.values()) {
            counts.put(s, 0L);
        }
        for (Room r : store.getRooms().values()) {
            counts.merge(r.getStatus(), 1L, Long::sum);
        }
        return counts;
    }

    public double getOccupancyRate() {
        int total = store.getRooms().size();
        if (total == 0) return 0.0;
        long occupied = store.getRooms().values().stream()
                .filter(r -> r.getStatus() == RoomStatus.OCCUPIED)
                .count();
        return Math.round((occupied * 10000.0) / total) / 100.0;
    }

    public double getTotalBilledRevenue() {
        return Math.round(store.getInvoices().values().stream()
                .mapToDouble(Invoice::getTotalAmount)
                .sum() * 100.0) / 100.0;
    }

    public double getTotalCollectedPayments() {
        return Math.round(store.getPayments().values().stream()
                .mapToDouble(Payment::getAmount)
                .sum() * 100.0) / 100.0;
    }

    public Map<ServiceCategory, Double> getServiceRevenueBreakdown() {
        Map<ServiceCategory, Double> map = new EnumMap<>(ServiceCategory.class);
        for (ServiceCharge sc : store.getServiceCharges().values()) {
            map.merge(sc.getCategory(), sc.getTotal(), Double::sum);
        }
        return map;
    }

    public List<Reservation> getArrivalsForDate(LocalDate date) {
        return store.getReservations().values().stream()
                .filter(r -> r.getStatus() == ReservationStatus.CONFIRMED && r.getCheckInDate().equals(date))
                .sorted(Comparator.comparingInt(Reservation::getRoomNumber))
                .collect(Collectors.toList());
    }

    public List<Reservation> getDeparturesForDate(LocalDate date) {
        return store.getReservations().values().stream()
                .filter(r -> r.getStatus() == ReservationStatus.CHECKED_IN && r.getCheckOutDate().equals(date))
                .sorted(Comparator.comparingInt(Reservation::getRoomNumber))
                .collect(Collectors.toList());
    }

    public List<Guest> getTopLoyaltyGuests(int limit) {
        return store.getGuests().values().stream()
                .sorted(Comparator.comparingInt(Guest::getLoyaltyPoints).reversed())
                .limit(limit)
                .collect(Collectors.toList());
    }
}
