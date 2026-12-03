package com.hotel.test;

import com.hotel.exception.InvalidOperationException;
import com.hotel.exception.RoomNotAvailableException;
import com.hotel.model.*;
import com.hotel.repository.DataStore;
import com.hotel.service.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

public class HotelSystemTest {
    private static int passed = 0;

    public static void main(String[] args) throws Exception {
        testBookingAndOverlapConflict();
        testFullStayLifecycleAndHousekeeping();
        testLoyaltyDiscountTaxAndPayments();
        testCancellationFeePolicy();
        testMaintenanceBlocksBooking();
        testPersistenceRoundTrip();
        testInvalidNumbersRejected();
        testPaidInvoiceStaysStable();
        testCancellationKeepsChargesAndCredit();
        testStayDateRules();
        testOpenRepairKeepsRoomClosed();
        testCorruptSaveIsBackedUp();
        System.out.println("\nALL " + passed + " HOTEL SYSTEM TESTS PASSED.");
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("Test failed: " + message);
        }
    }

    private static void assertEquals(double expected, double actual, String message) {
        if (Math.abs(expected - actual) > 0.02) {
            throw new AssertionError(String.format("%s (expected %.2f, got %.2f)", message, expected, actual));
        }
    }

    private static DataStore freshStore() {
        DataStore store = new DataStore();
        store.seedDemoData();
        return store;
    }

    private static void testBookingAndOverlapConflict() {
        DataStore store = freshStore();
        RoomService roomSvc = new RoomService(store);
        GuestService guestSvc = new GuestService(store);
        HousekeepingService hkSvc = new HousekeepingService(store, roomSvc);
        BillingService billSvc = new BillingService(store, guestSvc, roomSvc);
        ReservationService resSvc = new ReservationService(store, roomSvc, guestSvc, billSvc, hkSvc);

        Guest g = guestSvc.registerGuest("Test User", "9999999999", "t@e.com", "Passport", "P123", "");
        LocalDate ci = LocalDate.now().plusDays(10);
        LocalDate co = ci.plusDays(3);

        Reservation r = resSvc.createReservation(g.getGuestId(), 101, ci, co, 2, "");
        assertTrue(r.getStatus() == ReservationStatus.CONFIRMED, "Reservation should be CONFIRMED");

        boolean threw = false;
        try {
            resSvc.createReservation(g.getGuestId(), 101, ci.plusDays(1), co.plusDays(1), 1, "");
        } catch (RoomNotAvailableException e) {
            threw = true;
        }
        assertTrue(threw, "Overlapping booking on same room must throw RoomNotAvailableException");
        System.out.println("PASS: testBookingAndOverlapConflict");
        passed++;
    }

    private static void testFullStayLifecycleAndHousekeeping() {
        DataStore store = freshStore();
        RoomService roomSvc = new RoomService(store);
        GuestService guestSvc = new GuestService(store);
        HousekeepingService hkSvc = new HousekeepingService(store, roomSvc);
        BillingService billSvc = new BillingService(store, guestSvc, roomSvc);
        ReservationService resSvc = new ReservationService(store, roomSvc, guestSvc, billSvc, hkSvc);

        Guest g = guestSvc.registerGuest("Alice", "8888888888", "a@b.com", "ID", "ID1", "");
        LocalDate ci = LocalDate.now();
        Reservation r = resSvc.createReservation(g.getGuestId(), 102, ci, ci.plusDays(2), 1, "");

        resSvc.checkIn(r.getReservationId());
        assertTrue(roomSvc.getRoom(102).getStatus() == RoomStatus.OCCUPIED, "Room should be OCCUPIED after check-in");

        billSvc.addServiceCharge(r.getReservationId(), ServiceCategory.SPA, "Deep Tissue Massage", 80.0, 1);
        Invoice inv = resSvc.checkOut(r.getReservationId());

        assertTrue(r.getStatus() == ReservationStatus.CHECKED_OUT, "Reservation should be CHECKED_OUT");
        assertTrue(roomSvc.getRoom(102).getStatus() == RoomStatus.CLEANING, "Room should be CLEANING after check-out");
        assertTrue(inv.getServiceCharges() == 80.0, "Invoice should include $80 service charge");

        List<HousekeepingTask> pending = hkSvc.getPendingTasks();
        assertTrue(pending.stream().anyMatch(t -> t.getRoomNumber() == 102), "Turnover task must be auto-created");

        HousekeepingTask task = pending.stream().filter(t -> t.getRoomNumber() == 102).findFirst().orElseThrow();
        hkSvc.assignTask(task.getTaskId(), "STF-2");
        hkSvc.completeTask(task.getTaskId());
        assertTrue(roomSvc.getRoom(102).getStatus() == RoomStatus.AVAILABLE, "Room should be AVAILABLE after cleaning");
        System.out.println("PASS: testFullStayLifecycleAndHousekeeping");
        passed++;
    }

    private static void testLoyaltyDiscountTaxAndPayments() {
        DataStore store = freshStore();
        RoomService roomSvc = new RoomService(store);
        GuestService guestSvc = new GuestService(store);
        HousekeepingService hkSvc = new HousekeepingService(store, roomSvc);
        BillingService billSvc = new BillingService(store, guestSvc, roomSvc);
        ReservationService resSvc = new ReservationService(store, roomSvc, guestSvc, billSvc, hkSvc);

        // Use fixed Tuesday->Thursday dates so no weekend multiplier complicates exact assertion
        LocalDate tuesday = LocalDate.now().with(java.time.temporal.TemporalAdjusters.next(java.time.DayOfWeek.TUESDAY));
        Guest goldGuest = guestSvc.registerGuest("Gold VIP", "7777777777", "", "Passport", "G1", "");
        goldGuest.addLoyaltyPoints(1500); // GOLD = 10% discount on room charges

        Reservation r = resSvc.createReservation(goldGuest.getGuestId(), 101, tuesday, tuesday.plusDays(2), 1, "");
        billSvc.addServiceCharge(r.getReservationId(), ServiceCategory.MINIBAR, "Snacks", 20.0, 1);

        Invoice inv = billingServiceInvoice(billSvc, r.getReservationId());
        // Room: 2 * $120 = $240; Gold 10% discount = $24; Service = $20; Subtotal = 240 - 24 + 20 = 236; Tax 12% = 28.32; Total = 264.32
        assertEquals(240.0, inv.getRoomCharges(), "Room charges");
        assertEquals(24.0, inv.getLoyaltyDiscount(), "Gold loyalty discount");
        assertEquals(28.32, inv.getTaxAmount(), "12% GST");
        assertEquals(264.32, inv.getTotalAmount(), "Total invoice");

        billSvc.recordPayment(inv.getInvoiceId(), 100.0, PaymentMethod.CREDIT_CARD, "AUTH-1");
        assertEquals(164.32, inv.getBalanceDue(), "Partial payment balance");

        billSvc.recordPayment(inv.getInvoiceId(), 164.32, PaymentMethod.UPI, "UPI-99");
        assertTrue(inv.isSettled(), "Invoice should be settled");
        System.out.println("PASS: testLoyaltyDiscountTaxAndPayments");
        passed++;
    }

    private static Invoice billingServiceInvoice(BillingService billSvc, String resId) {
        return billSvc.generateOrUpdateInvoice(resId);
    }

    private static void testCancellationFeePolicy() {
        DataStore store = freshStore();
        RoomService roomSvc = new RoomService(store);
        GuestService guestSvc = new GuestService(store);
        HousekeepingService hkSvc = new HousekeepingService(store, roomSvc);
        BillingService billSvc = new BillingService(store, guestSvc, roomSvc);
        ReservationService resSvc = new ReservationService(store, roomSvc, guestSvc, billSvc, hkSvc);

        Guest g = guestSvc.registerGuest("Bob", "6666666666", "", "ID", "B1", "");
        // Same-day check-in -> late cancellation fee = 50% of 1 night ($120 * 0.5 = $60) + 12% tax = $67.20
        Reservation r = resSvc.createReservation(g.getGuestId(), 101, LocalDate.now(), LocalDate.now().plusDays(2), 1, "");
        Invoice inv = resSvc.cancelReservation(r.getReservationId());
        assertEquals(60.0, inv.getCancellationFee(), "Late cancellation fee");
        assertEquals(67.20, inv.getTotalAmount(), "Cancellation total with tax");
        assertTrue(roomSvc.getRoom(101).getStatus() == RoomStatus.AVAILABLE, "Room freed on cancel");
        System.out.println("PASS: testCancellationFeePolicy");
        passed++;
    }

    private static void testMaintenanceBlocksBooking() {
        DataStore store = freshStore();
        RoomService roomSvc = new RoomService(store);
        GuestService guestSvc = new GuestService(store);
        HousekeepingService hkSvc = new HousekeepingService(store, roomSvc);
        BillingService billSvc = new BillingService(store, guestSvc, roomSvc);
        ReservationService resSvc = new ReservationService(store, roomSvc, guestSvc, billSvc, hkSvc);

        hkSvc.reportMaintenance(103, "AC compressor repair");
        assertTrue(roomSvc.getRoom(103).getStatus() == RoomStatus.MAINTENANCE, "Room should be MAINTENANCE");

        boolean threw = false;
        try {
            resSvc.createReservation("G-101", 103, LocalDate.now().plusDays(5), LocalDate.now().plusDays(7), 1, "");
        } catch (RoomNotAvailableException e) {
            threw = true;
        }
        assertTrue(threw, "Maintenance room cannot be booked");
        System.out.println("PASS: testMaintenanceBlocksBooking");
        passed++;
    }

    private static void testPersistenceRoundTrip() throws Exception {
        Path tempFile = Files.createTempFile("hotel_test_", ".ser");
        try {
            DataStore store1 = freshStore();
            GuestService gs = new GuestService(store1);
            gs.registerGuest("Persisted Guest", "5555555555", "p@g.com", "Passport", "PX9", "");
            store1.save(tempFile);

            DataStore store2 = DataStore.loadOrSeed(tempFile);
            assertTrue(store2.getGuests().values().stream().anyMatch(g -> g.getFullName().equals("Persisted Guest")),
                    "Loaded store must contain saved guest");
        } finally {
            Files.deleteIfExists(tempFile);
        }
        System.out.println("PASS: testPersistenceRoundTrip");
        passed++;
    }

    private static final class Ctx {
        final DataStore store = freshStore();
        final RoomService rooms = new RoomService(store);
        final GuestService guests = new GuestService(store);
        final HousekeepingService tasks = new HousekeepingService(store, rooms);
        final BillingService billing = new BillingService(store, guests, rooms);
        final ReservationService stays = new ReservationService(store, rooms, guests, billing, tasks);

        Reservation book(int room, int startsIn, int nights) {
            LocalDate start = LocalDate.now().plusDays(startsIn);
            return stays.createReservation("G-103", room, start, start.plusDays(nights), 1, "");
        }
    }

    private static void assertRejected(Runnable action, String message) {
        try {
            action.run();
        } catch (com.hotel.exception.HotelException e) {
            return;
        }
        throw new AssertionError("Test failed: " + message);
    }

    private static void pass(String name) {
        System.out.println("PASS: " + name);
        passed++;
    }

    private static void testInvalidNumbersRejected() {
        Ctx c = new Ctx();
        String res = c.book(101, 0, 1).getReservationId();
        String inv = c.billing.generateOrUpdateInvoice(res).getInvoiceId();
        assertRejected(() -> c.billing.recordPayment(inv, Double.NaN, PaymentMethod.CASH, ""), "NaN payment");
        assertRejected(() -> c.billing.addServiceCharge(res, ServiceCategory.SPA, "x", Double.NaN, 1), "NaN charge");
        assertRejected(() -> c.rooms.updateRoomRate(101, Double.POSITIVE_INFINITY), "Infinite rate");
        pass("testInvalidNumbersRejected");
    }

    private static void testPaidInvoiceStaysStable() {
        Ctx c = new Ctx();
        String res = c.book(402, 10, 2).getReservationId();
        Invoice inv = c.billing.generateOrUpdateInvoice(res);
        double total = inv.getTotalAmount();
        c.billing.recordPayment(inv.getInvoiceId(), inv.getBalanceDue(), PaymentMethod.CASH, "");
        c.rooms.updateRoomRate(402, 1000);
        c.billing.generateOrUpdateInvoice(res);
        assertEquals(total, inv.getTotalAmount(), "Paid invoice total");
        assertEquals(0.0, inv.getBalanceDue(), "Paid invoice balance");
        pass("testPaidInvoiceStaysStable");
    }

    private static void testCancellationKeepsChargesAndCredit() {
        Ctx c = new Ctx();
        String res = c.book(101, 10, 2).getReservationId();
        Invoice inv = c.billing.generateOrUpdateInvoice(res);
        c.billing.recordPayment(inv.getInvoiceId(), 100, PaymentMethod.CASH, "");
        c.billing.addServiceCharge(res, ServiceCategory.AIRPORT_SHUTTLE, "Pickup", 50, 1);
        c.stays.cancelReservation(res);
        assertEquals(56.0, inv.getTotalAmount(), "Incurred service charge plus tax");
        assertEquals(44.0, inv.getCreditDue(), "Credit due");
        pass("testCancellationKeepsChargesAndCredit");
    }

    private static void testStayDateRules() {
        Ctx c = new Ctx();
        assertRejected(() -> c.book(101, -5, 2), "Past booking");
        String future = c.book(101, 30, 2).getReservationId();
        assertRejected(() -> c.stays.checkIn(future), "Early check-in");
        String today = c.book(102, 0, 2).getReservationId();
        c.rooms.updateRoomStatus(102, RoomStatus.CLEANING);
        assertRejected(() -> c.stays.checkIn(today), "Check-in to a room being cleaned");
        Reservation late = c.stays.getReservation("RES-1001");
        late.setCheckInDate(LocalDate.now().minusDays(3));
        late.setCheckOutDate(LocalDate.now().minusDays(1));
        assertRejected(() -> c.book(201, 0, 2), "Booking over an overdue guest");
        pass("testStayDateRules");
    }

    private static void testOpenRepairKeepsRoomClosed() {
        Ctx c = new Ctx();
        HousekeepingTask cleaning = c.tasks.createTask(101, "Turnover Cleaning", HousekeepingTask.Priority.LOW, "");
        HousekeepingTask repair = c.tasks.reportMaintenance(101, "Leak");
        c.tasks.completeTask(cleaning.getTaskId());
        assertTrue(c.rooms.getRoom(101).getStatus() == RoomStatus.MAINTENANCE, "Repair still open");
        c.tasks.completeTask(repair.getTaskId());
        assertTrue(c.rooms.getRoom(101).getStatus() == RoomStatus.AVAILABLE, "All tasks done");
        pass("testOpenRepairKeepsRoomClosed");
    }

    private static void testCorruptSaveIsBackedUp() throws Exception {
        Path dir = Files.createTempDirectory("hotel_test_");
        Path file = dir.resolve("state.ser");
        Files.writeString(file, "junk");
        DataStore.loadOrSeed(file);
        try (var files = Files.list(dir)) {
            assertTrue(files.anyMatch(f -> f.getFileName().toString().contains(".corrupt-")), "Backup created");
        }
        try (var files = Files.list(dir)) {
            for (Path f : files.toList()) Files.delete(f);
        }
        Files.delete(dir);
        pass("testCorruptSaveIsBackedUp");
    }
}
