package com.hotel.ui;

import com.hotel.exception.HotelException;
import com.hotel.model.*;
import com.hotel.repository.DataStore;
import com.hotel.service.*;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class HotelConsoleApp {
    private static final Path DATA_PATH = Path.of("data", "hotel_state.ser");

    private final DataStore store;
    private final RoomService roomService;
    private final GuestService guestService;
    private final HousekeepingService housekeepingService;
    private final BillingService billingService;
    private final ReservationService reservationService;
    private final ReportService reportService;
    private final ConsoleHelper ui;

    public HotelConsoleApp(DataStore store, Scanner scanner) {
        this.store = store;
        this.roomService = new RoomService(store);
        this.guestService = new GuestService(store);
        this.housekeepingService = new HousekeepingService(store, roomService);
        this.billingService = new BillingService(store, guestService, roomService);
        this.reservationService = new ReservationService(store, roomService, guestService, billingService, housekeepingService);
        this.reportService = new ReportService(store);
        this.ui = new ConsoleHelper(scanner);
    }

    public static void main(String[] args) {
        DataStore store = DataStore.loadOrSeed(DATA_PATH);
        try (Scanner scanner = new Scanner(System.in)) {
            new HotelConsoleApp(store, scanner).run();
        } catch (NoSuchElementException e) {
            System.out.println("\n  Input closed. Exiting without saving.");
        }
    }

    public void run() {
        boolean running = true;
        while (running) {
            ui.header("GRAND HORIZON HOTEL MANAGEMENT SYSTEM");
            System.out.printf("  Occupancy: %.1f%% | Rooms: %d | Guests: %d | Active Reservations: %d%n",
                    reportService.getOccupancyRate(),
                    store.getRooms().size(),
                    store.getGuests().size(),
                    store.getReservations().values().stream()
                            .filter(r -> r.getStatus() == ReservationStatus.CONFIRMED || r.getStatus() == ReservationStatus.CHECKED_IN)
                            .count());
            System.out.println("------------------------------------------------------------");
            System.out.println("  1. Front Desk (Check-In / Check-Out)");
            System.out.println("  2. Reservations (Book / Modify / Cancel / List)");
            System.out.println("  3. Rooms & Availability");
            System.out.println("  4. Guests & Loyalty Program");
            System.out.println("  5. Billing, Services & Payments");
            System.out.println("  6. Housekeeping & Maintenance");
            System.out.println("  7. Reports & Analytics");
            System.out.println("  8. Save State");
            System.out.println("  9. Reset Demo Data");
            System.out.println("  0. Save & Exit");
            System.out.println("------------------------------------------------------------");

            int choice = ui.readInt("  Select option: ");
            try {
                switch (choice) {
                    case 1 -> frontDeskMenu();
                    case 2 -> reservationsMenu();
                    case 3 -> roomsMenu();
                    case 4 -> guestsMenu();
                    case 5 -> billingMenu();
                    case 6 -> housekeepingMenu();
                    case 7 -> reportsMenu();
                    case 8 -> saveState();
                    case 9 -> {
                        store.resetAndSeed();
                        System.out.println("  [OK] Demo data reset.");
                    }
                    case 0 -> {
                        saveState();
                        running = false;
                        System.out.println("  Goodbye!");
                    }
                    default -> System.out.println("  [!] Unknown option.");
                }
            } catch (HotelException e) {
                System.out.println("  [ERROR] " + e.getMessage());
            } catch (Exception e) {
                System.out.println("  [UNEXPECTED ERROR] " + e.getMessage());
            }
        }
    }

    private void frontDeskMenu() {
        ui.header("FRONT DESK");
        System.out.println("  1. Check-In Confirmed Reservation");
        System.out.println("  2. Check-Out Occupied Reservation");
        System.out.println("  3. Today's Arrivals & Departures");
        System.out.println("  0. Back");
        int ch = ui.readInt("  Choice: ");
        switch (ch) {
            case 1 -> {
                String resId = ui.readRequired("  Reservation ID (e.g. RES-1002): ");
                reservationService.checkIn(resId);
                System.out.println("  [OK] Checked in " + resId);
            }
            case 2 -> {
                String resId = ui.readRequired("  Reservation ID: ");
                Invoice inv = reservationService.checkOut(resId);
                System.out.println("  [OK] Checked out " + resId + ". Room marked CLEANING & housekeeping task created.");
                printInvoice(inv);
            }
            case 3 -> {
                LocalDate today = LocalDate.now();
                System.out.println("  -- Arrivals (" + today + ") --");
                reportService.getArrivalsForDate(today).forEach(r -> System.out.println("  " + r));
                System.out.println("  -- Departures (" + today + ") --");
                reportService.getDeparturesForDate(today).forEach(r -> System.out.println("  " + r));
            }
        }
    }

    private void reservationsMenu() {
        ui.header("RESERVATIONS");
        System.out.println("  1. List All Reservations");
        System.out.println("  2. Create New Reservation");
        System.out.println("  3. Modify Reservation Dates");
        System.out.println("  4. Cancel Reservation");
        System.out.println("  0. Back");
        int ch = ui.readInt("  Choice: ");
        switch (ch) {
            case 1 -> reservationService.getAllReservations().forEach(r -> System.out.println("  " + r));
            case 2 -> {
                String guestId = ui.readRequired("  Guest ID: ");
                LocalDate checkIn = ui.readDate("  Check-In");
                LocalDate checkOut = ui.readDate("  Check-Out");
                int guests = ui.readInt("  Number of guests: ");
                List<Room> avail = roomService.findAvailableRooms(checkIn, checkOut, null, guests);
                if (avail.isEmpty()) {
                    System.out.println("  [!] No rooms available for those dates and guest count.");
                    return;
                }
                System.out.println("  Available Rooms:");
                avail.forEach(r -> System.out.println("    " + r));
                int roomNo = ui.readInt("  Select Room Number: ");
                String req = ui.readLine("  Special Requests (optional): ");
                Reservation res = reservationService.createReservation(guestId, roomNo, checkIn, checkOut, guests, req);
                System.out.println("  [OK] Created: " + res);
            }
            case 3 -> {
                String resId = ui.readRequired("  Reservation ID: ");
                LocalDate ci = ui.readDate("  New Check-In");
                LocalDate co = ui.readDate("  New Check-Out");
                reservationService.modifyDates(resId, ci, co);
                System.out.println("  [OK] Dates updated.");
            }
            case 4 -> {
                String resId = ui.readRequired("  Reservation ID: ");
                Invoice inv = reservationService.cancelReservation(resId);
                System.out.println("  [OK] Cancelled " + resId + ". Cancellation fee: $" + String.format("%.2f", inv.getCancellationFee()));
                printInvoice(inv);
            }
        }
    }

    private void roomsMenu() {
        ui.header("ROOMS & AVAILABILITY");
        System.out.println("  1. List All Rooms");
        System.out.println("  2. Search Available Rooms by Date & Type");
        System.out.println("  3. Add New Room");
        System.out.println("  4. Update Room Rate");
        System.out.println("  0. Back");
        int ch = ui.readInt("  Choice: ");
        switch (ch) {
            case 1 -> roomService.getAllRooms().forEach(r -> System.out.println("  " + r));
            case 2 -> {
                LocalDate ci = ui.readDate("  Check-In");
                LocalDate co = ui.readDate("  Check-Out");
                RoomType type = ui.readEnum("  Room Type (blank for any): ", RoomType.class, true);
                int cap = ui.readInt("  Min Guests: ");
                List<Room> avail = roomService.findAvailableRooms(ci, co, type, cap);
                if (avail.isEmpty()) System.out.println("  No matching rooms available.");
                else avail.forEach(r -> System.out.println("  " + r));
            }
            case 3 -> {
                int num = ui.readInt("  Room Number: ");
                int floor = ui.readInt("  Floor: ");
                RoomType type = ui.readEnum("  Select Room Type: ", RoomType.class, false);
                double rate = ui.readDouble("  Nightly Rate (0 for default $" + type.getDefaultRate() + "): ");
                String am = ui.readLine("  Amenities (comma-separated): ");
                List<String> amenities = am.isBlank() ? List.of() : Arrays.stream(am.split(",")).map(String::trim).toList();
                Room created = roomService.addRoom(num, floor, type, rate, amenities);
                System.out.println("  [OK] Added: " + created);
            }
            case 4 -> {
                int num = ui.readInt("  Room Number: ");
                double rate = ui.readDouble("  New Nightly Rate: ");
                roomService.updateRoomRate(num, rate);
                System.out.println("  [OK] Rate updated.");
            }
        }
    }

    private void guestsMenu() {
        ui.header("GUESTS & LOYALTY");
        System.out.println("  1. List All Guests");
        System.out.println("  2. Register New Guest");
        System.out.println("  3. Search Guests");
        System.out.println("  0. Back");
        int ch = ui.readInt("  Choice: ");
        switch (ch) {
            case 1 -> guestService.getAllGuests().forEach(g -> System.out.println("  " + g));
            case 2 -> {
                String name = ui.readRequired("  Full Name: ");
                String phone = ui.readRequired("  Phone: ");
                String email = ui.readLine("  Email: ");
                String idType = ui.readRequired("  ID Type (Passport/Aadhaar/DL): ");
                String idNum = ui.readRequired("  ID Number: ");
                String prefs = ui.readLine("  Preferences: ");
                Guest g = guestService.registerGuest(name, phone, email, idType, idNum, prefs);
                System.out.println("  [OK] Registered: " + g);
            }
            case 3 -> {
                String q = ui.readRequired("  Search query (name/phone/email/ID): ");
                guestService.searchGuests(q).forEach(g -> System.out.println("  " + g));
            }
        }
    }

    private void billingMenu() {
        ui.header("BILLING, SERVICES & PAYMENTS");
        System.out.println("  1. Add Service Charge to Reservation");
        System.out.println("  2. Generate / View Itemized Invoice");
        System.out.println("  3. Record Payment");
        System.out.println("  0. Back");
        int ch = ui.readInt("  Choice: ");
        switch (ch) {
            case 1 -> {
                String resId = ui.readRequired("  Reservation ID: ");
                ServiceCategory cat = ui.readEnum("  Service Category: ", ServiceCategory.class, false);
                String desc = ui.readRequired("  Description: ");
                double price = ui.readDouble("  Unit Price ($): ");
                int qty = ui.readInt("  Quantity: ");
                ServiceCharge sc = billingService.addServiceCharge(resId, cat, desc, price, qty);
                System.out.printf("  [OK] Added %s ($%.2f)%n", sc.getChargeId(), sc.getTotal());
            }
            case 2 -> {
                String resId = ui.readRequired("  Reservation ID: ");
                Invoice inv = billingService.generateOrUpdateInvoice(resId);
                printInvoice(inv);
            }
            case 3 -> {
                String invId = ui.readRequired("  Invoice ID: ");
                Invoice inv = billingService.getInvoice(invId);
                System.out.printf("  Balance Due: $%.2f%n", inv.getBalanceDue());
                double amt = ui.readDouble("  Payment Amount ($): ");
                PaymentMethod method = ui.readEnum("  Payment Method: ", PaymentMethod.class, false);
                String ref = ui.readLine("  Reference #: ");
                Payment p = billingService.recordPayment(invId, amt, method, ref);
                System.out.printf("  [OK] Payment %s recorded. Remaining Balance: $%.2f%n",
                        p.getPaymentId(), inv.getBalanceDue());
            }
        }
    }

    private void housekeepingMenu() {
        ui.header("HOUSEKEEPING & MAINTENANCE");
        System.out.println("  1. View Pending Tasks");
        System.out.println("  2. View All Tasks");
        System.out.println("  3. Assign Task to Staff");
        System.out.println("  4. Complete Task");
        System.out.println("  5. Report Maintenance Issue");
        System.out.println("  0. Back");
        int ch = ui.readInt("  Choice: ");
        switch (ch) {
            case 1 -> housekeepingService.getPendingTasks().forEach(t -> System.out.println("  " + t));
            case 2 -> housekeepingService.getAllTasks().forEach(t -> System.out.println("  " + t));
            case 3 -> {
                store.getStaffMembers().values().forEach(s -> System.out.println("  " + s));
                String taskId = ui.readRequired("  Task ID: ");
                String staffId = ui.readRequired("  Staff ID: ");
                housekeepingService.assignTask(taskId, staffId);
                System.out.println("  [OK] Assigned.");
            }
            case 4 -> {
                String taskId = ui.readRequired("  Task ID: ");
                housekeepingService.completeTask(taskId);
                int room = housekeepingService.getTask(taskId).getRoomNumber();
                System.out.println("  [OK] Task completed. Room " + room + " is now "
                        + roomService.getRoom(room).getStatus() + ".");
            }
            case 5 -> {
                int roomNo = ui.readInt("  Room Number: ");
                String issue = ui.readRequired("  Issue Description: ");
                HousekeepingTask t = housekeepingService.reportMaintenance(roomNo, issue);
                System.out.println("  [OK] Room placed in MAINTENANCE. Task: " + t.getTaskId());
            }
        }
    }

    private void reportsMenu() {
        ui.header("REPORTS & ANALYTICS");
        System.out.printf("  Occupancy Rate        : %.2f%%%n", reportService.getOccupancyRate());
        System.out.printf("  Total Billed Revenue  : $%.2f%n", reportService.getTotalBilledRevenue());
        System.out.printf("  Total Collected       : $%.2f%n", reportService.getTotalCollectedPayments());

        System.out.println("\n  Room Status Breakdown:");
        for (Map.Entry<RoomStatus, Long> e : reportService.getRoomStatusCounts().entrySet()) {
            System.out.printf("    %-12s : %d%n", e.getKey(), e.getValue());
        }

        System.out.println("\n  Service Revenue Breakdown:");
        Map<ServiceCategory, Double> svc = reportService.getServiceRevenueBreakdown();
        if (svc.isEmpty()) System.out.println("    (No service charges yet)");
        else svc.forEach((k, v) -> System.out.printf("    %-30s : $%.2f%n", k.getLabel(), v));

        System.out.println("\n  Top Loyalty Guests:");
        reportService.getTopLoyaltyGuests(5).forEach(g -> System.out.println("    " + g));
    }

    private void printInvoice(Invoice inv) {
        System.out.println("\n  ---------------- INVOICE " + inv.getInvoiceId() + " ----------------");
        System.out.println("  Reservation      : " + inv.getReservationId());
        System.out.printf("  Room Charges     : $%.2f%n", inv.getRoomCharges());
        System.out.printf("  Service Charges  : $%.2f%n", inv.getServiceCharges());
        System.out.printf("  Loyalty Discount : -$%.2f%n", inv.getLoyaltyDiscount());
        if (inv.getCancellationFee() > 0) {
            System.out.printf("  Cancellation Fee : $%.2f%n", inv.getCancellationFee());
        }
        System.out.printf("  Tax (12%% GST)    : $%.2f%n", inv.getTaxAmount());
        System.out.printf("  TOTAL AMOUNT     : $%.2f%n", inv.getTotalAmount());
        System.out.printf("  Paid Amount      : $%.2f%n", inv.getPaidAmount());
        System.out.printf("  BALANCE DUE      : $%.2f%n", inv.getBalanceDue());
        if (inv.getCreditDue() > 0) {
            System.out.printf("  CREDIT DUE GUEST : $%.2f%n", inv.getCreditDue());
        }
        System.out.println("  --------------------------------------------------");
    }

    private void saveState() {
        try {
            store.save(DATA_PATH);
            System.out.println("  [OK] State saved to " + DATA_PATH);
        } catch (IOException e) {
            System.out.println("  [!] Failed to save state: " + e.getMessage());
        }
    }
}
