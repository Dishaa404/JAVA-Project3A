# Grand Horizon Hotel Management System

A Java console application for managing hotel rooms, guests, reservations,
billing, housekeeping, staff, and operational reports.

The project uses an in-memory data store backed by Java object serialization.
No database or third-party framework is required.

## Table of Contents

- [Overview](#overview)
- [Features](#features)
- [System Architecture](#system-architecture)
- [Project Structure](#project-structure)
- [Domain Model](#domain-model)
- [Business Rules](#business-rules)
- [Console Menu](#console-menu)
- [Persistence](#persistence)
- [Requirements](#requirements)
- [Running the Application](#running-the-application)
- [Running the Tests](#running-the-tests)
- [Development with VS Code](#development-with-vs-code)
- [Data and Calculations](#data-and-calculations)
- [Limitations](#limitations)

## Overview

Grand Horizon is a single-user console application that demonstrates a
layered Java hotel-management system:

1. The UI layer collects input and displays results.
2. The service layer validates operations and applies business rules.
3. The repository/model layer stores and represents application data.
4. Java serialization persists the complete data store to a `.ser` file.

The application starts by loading `data/hotel_state.ser`. If the file is
missing or cannot be loaded, it seeds demo rooms, guests, staff, and
reservations.

## Features

### Reservation Management

- Create reservations for registered guests.
- Search rooms by date range, room type, and minimum capacity.
- Prevent overlapping reservations on the same room.
- Modify check-in and check-out dates.
- Cancel confirmed reservations.
- Apply a late-cancellation fee.
- View all reservations sorted by check-in date.

### Front Desk

- Check guests into confirmed reservations.
- Check guests out of occupied reservations.
- Automatically move checked-out rooms to cleaning status.
- Automatically create a high-priority housekeeping turnover task.
- View today's arrivals and departures.

### Room Management

- List rooms and their current status.
- Add rooms with floor, type, rate, and amenities.
- Update room rates.
- Search for available rooms for a date range.
- Track available, reserved, occupied, cleaning, and maintenance status.
- Block bookings for rooms under maintenance.

### Guest and Loyalty Management

- Register guests with contact and identification details.
- Store guest preferences.
- Search guests by ID, name, phone, or email.
- Rank guests by loyalty points.
- Automatically assign Bronze, Silver, Gold, or Platinum tier discounts.
- Award one loyalty point for each whole dollar paid.

### Billing and Payments

- Generate and update itemized invoices.
- Calculate room charges by individual stay date.
- Apply a 15% premium for Friday and Saturday nights.
- Apply loyalty discounts to room charges.
- Add room service, laundry, spa, minibar, shuttle, and conference charges.
- Apply 12% hospitality GST.
- Record partial or full payments.
- Prevent overpayments and payments to settled invoices.
- Support cash, credit card, debit card, UPI, and bank transfer methods.

### Housekeeping and Maintenance

- Create housekeeping and maintenance tasks.
- View pending or complete task lists.
- Assign tasks to staff.
- Mark tasks in progress or completed.
- Automatically restore cleaned rooms to available status.
- Report maintenance issues and place rooms in maintenance.
- Prevent occupied rooms from being placed in maintenance.

### Reports

- Occupancy percentage based on occupied rooms.
- Room status breakdown.
- Total billed revenue.
- Total collected payments.
- Revenue grouped by service category.
- Today's arrivals and departures.
- Top guests by loyalty points.

## System Architecture

### Model

Classes in `src/com/hotel/model` represent domain entities and enumerations.
Most entities implement `Serializable` so the complete application state can
be written and restored.

### Repository

`DataStore` maintains concurrent maps for rooms, guests, reservations,
service charges, invoices, payments, housekeeping tasks, and staff. It also:

- Generates sequential IDs.
- Seeds demo data.
- Serializes state to disk.
- Restores state or seeds a fresh store after load failures.
- Clears and resets demo data.

### Services

The service classes contain the business logic:

- `ReservationService`: reservations and the stay lifecycle.
- `RoomService`: room inventory, status, rates, and availability.
- `GuestService`: guest registration, lookup, search, and loyalty points.
- `BillingService`: room rates, discounts, tax, invoices, and payments.
- `HousekeepingService`: cleaning and maintenance workflows.
- `ReportService`: occupancy, revenue, status, and service analytics.

### UI

`HotelConsoleApp` owns the menu and coordinates the services.
`ConsoleHelper` validates numeric, date, required-text, and enum input.
The UI catches application exceptions and displays them without terminating
the main menu loop.

## Project Structure

```text
HOTELMANAGEMENT/
|-- run.ps1
|-- README.md
|-- data/
|   `-- hotel_state.ser
|-- src/
|   `-- com/hotel/
|       |-- exception/
|       |-- model/
|       |-- repository/
|       |-- service/
|       |-- test/
|       `-- ui/
`-- out/
```

The Java packages are:

| Package | Responsibility |
| --- | --- |
| `com.hotel.model` | Entities and enum values |
| `com.hotel.repository` | In-memory persistence and demo seeding |
| `com.hotel.service` | Validation and business operations |
| `com.hotel.ui` | Console menus and input handling |
| `com.hotel.exception` | Domain-specific exceptions |
| `com.hotel.test` | Standalone behavioral test suite |

## Domain Model

### Rooms

Each room has a number, floor, type, status, nightly rate, amenities, and
optional maintenance notes.

Room types and default capacities are:

| Room Type | Default Nightly Rate | Maximum Guests |
| --- | ---: | ---: |
| Standard | $120 | 2 |
| Deluxe | $190 | 3 |
| Junior Suite | $320 | 4 |
| Executive Suite | $480 | 4 |
| Presidential Penthouse | $850 | 6 |

Room statuses are `AVAILABLE`, `RESERVED`, `OCCUPIED`, `CLEANING`, and
`MAINTENANCE`.

### Reservations

A reservation connects a guest to a room and date range. It records guest
count, status, creation time, actual check-in/out times, and special requests.

Reservation statuses are `CONFIRMED`, `CHECKED_IN`, `CHECKED_OUT`,
`CANCELLED`, and `NO_SHOW`.

### Guests and Loyalty

A guest stores contact information, identification, preferences, registration
time, and loyalty points.

| Tier | Minimum Points | Room Discount |
| --- | ---: | ---: |
| Bronze | 0 | 0% |
| Silver | 500 | 5% |
| Gold | 1,500 | 10% |
| Platinum | 3,500 | 15% |

### Billing

An invoice can contain room charges, extra service charges, loyalty discount,
cancellation fee, tax, and payment totals.

Payment methods are `CASH`, `CREDIT_CARD`, `DEBIT_CARD`, `UPI`, and
`BANK_TRANSFER`.

Service categories are room service/dining, laundry/dry cleaning, spa/wellness,
minibar, airport shuttle, and conference/business center.

### Housekeeping

Tasks have a room, type, priority, status, optional staff assignment, notes,
creation time, and completion time.

Priorities are `LOW`, `NORMAL`, `HIGH`, and `URGENT`. Task statuses are
`PENDING`, `IN_PROGRESS`, and `COMPLETED`.

Staff roles include receptionist, housekeeping, maintenance, manager, and
concierge.

## Business Rules

### Availability

- Check-out must occur after check-in.
<<<<<<< HEAD
- New reservations cannot start in the past.
- Check-in is allowed only during the booked stay, and not into a room being cleaned.
- An overdue checked-in guest still holds the room.
=======
>>>>>>> 5987057db4d369c855572dc11ce5e23be29fa631
- Guest count must be positive and cannot exceed room capacity.
- A room cannot be booked while in maintenance.
- Confirmed and checked-in reservations block overlapping dates.
- Cancelled and checked-out reservations do not block availability.

Half-open date overlap is used: the check-in date is inclusive and the
check-out date is exclusive.

### Stay Lifecycle

```text
Create reservation -> Confirmed
Confirmed -> Checked in
Checked in -> Checked out
Checked out -> Room cleaning -> Task complete -> Room available
```

Only confirmed reservations can be checked in or cancelled. Only checked-in
reservations can be checked out.

### Room Pricing

Room charges are calculated one night at a time. Friday and Saturday nights
are multiplied by `1.15`; other nights use the normal nightly rate.

### Loyalty Discount

<<<<<<< HEAD
The guest's tier and the room's nightly rate are fixed when the reservation is
created (older saved reservations fix them at their next invoice). The discount is
=======
The guest's tier is based on their current loyalty points. The discount is
>>>>>>> 5987057db4d369c855572dc11ce5e23be29fa631
applied only to room charges, not to service charges or tax.

### Tax

The GST/tax rate is 12%. It is calculated after the room discount and extra
service charges are combined.

Formula:

```text
subtotal = room charges - loyalty discount + service charges
tax = subtotal * 12%
total = subtotal + tax
```

### Cancellation Fee

Cancelling on or after the scheduled check-in date incurs 50% of the room's
nightly rate. The fee is also subject to 12% tax.

<<<<<<< HEAD
Early cancellation currently has no fee. Service charges already incurred stay
on the invoice, and any overpayment is shown as credit due to the guest.
=======
Early cancellation currently has no fee.
>>>>>>> 5987057db4d369c855572dc11ce5e23be29fa631

### Loyalty Points

Each successful payment awards `floor(payment amount)` loyalty points.
For example, a payment of $164.32 awards 164 points.

## Console Menu

The main menu provides:

1. Front Desk
2. Reservations
3. Rooms and Availability
4. Guests and Loyalty
5. Billing, Services, and Payments
6. Housekeeping and Maintenance
7. Reports and Analytics
8. Save State
9. Reset Demo Data
0. Save and Exit

The application saves data explicitly through menu options 8 or 0. The save
and exit option writes `data/hotel_state.ser` before exiting.

## Persistence

The system uses Java serialization rather than SQL or a separate database:

- Save path: `data/hotel_state.ser`
- Format: Java object serialization
- Store type: `DataStore`
- Collection implementation: `ConcurrentHashMap`

To reset corrupted or unwanted state:

1. Start the application.
2. Choose menu option `9`.
3. Choose menu option `8` or `0` to save the reset state.

Deleting `data/hotel_state.ser` also causes the application to seed fresh
demo data on the next launch.

## Requirements

- JDK 17 or later is recommended.
- PowerShell on Windows for `run.ps1`.
- A terminal that supports standard input and output.
- No external Java libraries are required.

## Running the Application

From the project root:

```powershell
.\run.ps1
```

The script:

1. Creates `out/` if necessary.
2. Compiles every Java source under `src/`.
3. Launches `com.hotel.ui.HotelConsoleApp`.

Manual compilation and launch:

```powershell
$sources = Get-ChildItem -Path src -Recurse -Filter *.java |
    ForEach-Object { $_.FullName }
New-Item -ItemType Directory -Force -Path out | Out-Null
javac -d out $sources
java -cp out com.hotel.ui.HotelConsoleApp
```

## Running the Tests

Compile and run the standalone test suite:

```powershell
$sources = Get-ChildItem -Path src -Recurse -Filter *.java |
    ForEach-Object { $_.FullName }
New-Item -ItemType Directory -Force -Path out | Out-Null
javac -d out $sources
java -cp out com.hotel.test.HotelSystemTest
```

The suite currently verifies:

- Reservation overlap conflicts.
- Check-in, service charges, check-out, and housekeeping turnover.
- Loyalty discounts, GST, and partial/full payments.
- Same-day cancellation fees.
- Maintenance availability restrictions.
- Serialization and deserialization persistence.
<<<<<<< HEAD
- Rejection of invalid numbers.
- Stable pricing on paid invoices.
- Cancellation charges and guest credit.
- Booking, check-in and overstay date rules.
- Open repairs keeping a room closed.
- Backup of an unreadable save file.
=======
>>>>>>> 5987057db4d369c855572dc11ce5e23be29fa631

## Development with VS Code

The `.vscode/settings.json` file defines `src/` as the Java source path.
The `.vscode/launch.json` file provides a launch configuration named
`Hotel Console App`.

Use `Run and Debug` in VS Code, select `Hotel Console App`, and start the
application.

## Data and Calculations

Demo data includes:

- Ten rooms across four floors.
- Four staff members.
- Three guests.
- One checked-in reservation.
- One confirmed upcoming reservation.
- A seeded dinner and beverage service charge.

All monetary calculations use Java `double` values and are rounded to two
decimal places at calculation boundaries. Exact currency arithmetic with
`BigDecimal` would be a future improvement for financial production use.

## Limitations

- Console interface only; no graphical or web interface.
- Local single-process in-memory storage and Java serialization.
- No authentication or role-based access control.
- No concurrency lock across simultaneous UI processes.
- Guest ID documents are stored as strings.
- Room type is not changed from the current room menu.
- Guest details and staff records are not edited through dedicated menus.
- `NO_SHOW` is an existing reservation state but has no console workflow.
- Payment and guest history are reportable only through programmatic service
  methods or stored state.
- Currency calculations use floating-point values rather than `BigDecimal`.
