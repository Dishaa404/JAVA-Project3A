package com.hotel.repository;

import com.hotel.model.*;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class DataStore implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Map<Integer, Room> rooms = new ConcurrentHashMap<>();
    private final Map<String, Guest> guests = new ConcurrentHashMap<>();
    private final Map<String, Reservation> reservations = new ConcurrentHashMap<>();
    private final Map<String, ServiceCharge> serviceCharges = new ConcurrentHashMap<>();
    private final Map<String, Invoice> invoices = new ConcurrentHashMap<>();
    private final Map<String, Payment> payments = new ConcurrentHashMap<>();
    private final Map<String, HousekeepingTask> housekeepingTasks = new ConcurrentHashMap<>();
    private final Map<String, StaffMember> staffMembers = new ConcurrentHashMap<>();

    private final AtomicInteger guestSeq = new AtomicInteger(100);
    private final AtomicInteger reservationSeq = new AtomicInteger(1000);
    private final AtomicInteger chargeSeq = new AtomicInteger(500);
    private final AtomicInteger invoiceSeq = new AtomicInteger(2000);
    private final AtomicInteger paymentSeq = new AtomicInteger(3000);
    private final AtomicInteger taskSeq = new AtomicInteger(400);

    public String nextGuestId() { return "G-" + guestSeq.incrementAndGet(); }
    public String nextReservationId() { return "RES-" + reservationSeq.incrementAndGet(); }
    public String nextChargeId() { return "CHG-" + chargeSeq.incrementAndGet(); }
    public String nextInvoiceId() { return "INV-" + invoiceSeq.incrementAndGet(); }
    public String nextPaymentId() { return "PAY-" + paymentSeq.incrementAndGet(); }
    public String nextTaskId() { return "HK-" + taskSeq.incrementAndGet(); }

    public Map<Integer, Room> getRooms() { return rooms; }
    public Map<String, Guest> getGuests() { return guests; }
    public Map<String, Reservation> getReservations() { return reservations; }
    public Map<String, ServiceCharge> getServiceCharges() { return serviceCharges; }
    public Map<String, Invoice> getInvoices() { return invoices; }
    public Map<String, Payment> getPayments() { return payments; }
    public Map<String, HousekeepingTask> getHousekeepingTasks() { return housekeepingTasks; }
    public Map<String, StaffMember> getStaffMembers() { return staffMembers; }

    public void save(Path filePath) throws IOException {
        if (filePath.getParent() != null) {
            Files.createDirectories(filePath.getParent());
        }
        try (ObjectOutputStream oos = new ObjectOutputStream(new BufferedOutputStream(Files.newOutputStream(filePath)))) {
            oos.writeObject(this);
        }
    }

    public static DataStore loadOrSeed(Path filePath) {
        if (filePath != null && Files.exists(filePath)) {
            try (ObjectInputStream ois = new ObjectInputStream(new BufferedInputStream(Files.newInputStream(filePath)))) {
                return (DataStore) ois.readObject();
            } catch (Exception e) {
                System.err.println("Warning: Could not load saved state (" + e.getMessage() + ").");
                backUp(filePath);
            }
        }
        DataStore store = new DataStore();
        store.seedDemoData();
        return store;
    }

    private static void backUp(Path filePath) {
        Path backup = filePath.resolveSibling(filePath.getFileName() + ".corrupt-" + System.currentTimeMillis());
        try {
            Files.copy(filePath, backup);
            System.err.println("The unreadable file was backed up to " + backup + ". Seeding fresh data.");
        } catch (IOException e) {
            // Stop rather than risk overwriting the only copy on the next save.
            throw new UncheckedIOException("Could not back up unreadable state file " + filePath, e);
        }
    }

    public void resetAndSeed() {
        rooms.clear();
        guests.clear();
        reservations.clear();
        serviceCharges.clear();
        invoices.clear();
        payments.clear();
        housekeepingTasks.clear();
        staffMembers.clear();
        seedDemoData();
    }

    public void seedDemoData() {
        // Rooms across 4 floors
        addSeedRoom(101, 1, RoomType.STANDARD, 120.0, List.of("Wi-Fi", "Smart TV", "Queen Bed"));
        addSeedRoom(102, 1, RoomType.STANDARD, 120.0, List.of("Wi-Fi", "Smart TV", "Twin Beds"));
        addSeedRoom(103, 1, RoomType.STANDARD, 125.0, List.of("Wi-Fi", "Smart TV", "Garden View"));
        addSeedRoom(201, 2, RoomType.DELUXE, 190.0, List.of("Wi-Fi", "King Bed", "Balcony", "Minibar"));
        addSeedRoom(202, 2, RoomType.DELUXE, 195.0, List.of("Wi-Fi", "King Bed", "Work Desk", "Minibar"));
        addSeedRoom(203, 2, RoomType.DELUXE, 200.0, List.of("Wi-Fi", "King Bed", "City View", "Bathtub"));
        addSeedRoom(301, 3, RoomType.SUITE, 320.0, List.of("Wi-Fi", "Living Area", "Kitchenette", "Espresso Machine"));
        addSeedRoom(302, 3, RoomType.SUITE, 340.0, List.of("Wi-Fi", "Living Area", "Balcony", "Jacuzzi"));
        addSeedRoom(401, 4, RoomType.EXECUTIVE_SUITE, 480.0, List.of("Wi-Fi", "Meeting Space", "Lounge Access", "Butler"));
        addSeedRoom(402, 4, RoomType.PENTHOUSE, 850.0, List.of("Private Terrace", "Panoramic View", "2 Bedrooms", "Butler"));

        // Staff
        staffMembers.put("STF-1", new StaffMember("STF-1", "Aarav Mehta", StaffMember.Role.RECEPTIONIST, "Morning"));
        staffMembers.put("STF-2", new StaffMember("STF-2", "Priya Nair", StaffMember.Role.HOUSEKEEPING, "Morning"));
        staffMembers.put("STF-3", new StaffMember("STF-3", "Rohan Verma", StaffMember.Role.MAINTENANCE, "Day"));
        staffMembers.put("STF-4", new StaffMember("STF-4", "Elena Rostova", StaffMember.Role.MANAGER, "Day"));

        // Guests
        Guest g1 = new Guest(nextGuestId(), "Ananya Sharma", "+91-9876501122", "ananya@example.com", "Passport", "Z482910", "High floor, quiet room");
        g1.addLoyaltyPoints(1800); // Gold
        guests.put(g1.getGuestId(), g1);

        Guest g2 = new Guest(nextGuestId(), "Vikram Kapoor", "+91-9811122334", "vikram.k@example.com", "Aadhaar", "XXXX-4910", "Extra pillows");
        g2.addLoyaltyPoints(650); // Silver
        guests.put(g2.getGuestId(), g2);

        Guest g3 = new Guest(nextGuestId(), "Sophia Chen", "+1-415-555-0192", "sophia.chen@example.com", "Passport", "US992011", "Vegan breakfast");
        guests.put(g3.getGuestId(), g3);

        // Seed 1 Checked-In Reservation and 1 Confirmed Upcoming Reservation
        LocalDate today = LocalDate.now();
        Reservation r1 = new Reservation(nextReservationId(), g1.getGuestId(), 201,
                today.minusDays(1), today.plusDays(2), 2, "Late checkout requested");
        r1.setStatus(ReservationStatus.CHECKED_IN);
        r1.setActualCheckIn(today.minusDays(1).atTime(14, 15));
        reservations.put(r1.getReservationId(), r1);
        rooms.get(201).setStatus(RoomStatus.OCCUPIED);

        ServiceCharge sc1 = new ServiceCharge(nextChargeId(), r1.getReservationId(),
                ServiceCategory.ROOM_SERVICE, "Dinner & Beverages", 45.00, 1);
        serviceCharges.put(sc1.getChargeId(), sc1);

        Reservation r2 = new Reservation(nextReservationId(), g2.getGuestId(), 301,
                today, today.plusDays(3), 2, "Airport pickup");
        reservations.put(r2.getReservationId(), r2);
        rooms.get(301).setStatus(RoomStatus.RESERVED);
    }

    private void addSeedRoom(int number, int floor, RoomType type, double rate, List<String> amenities) {
        rooms.put(number, new Room(number, floor, type, rate, amenities));
    }
}
