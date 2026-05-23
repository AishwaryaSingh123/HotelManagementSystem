# 🏨 Hotel Management System (Oberoi Luxury Edition)

**A complete, production-quality JavaFX desktop application for managing a luxury hotel suite.**
Built with clean MVC architecture, fully persistent cloud data via Supabase, and a premium "Light Cream & Gold" aesthetic.

---

## 📌 Table of Contents

1. [Project Overview & Features](#1-project-overview--features)
2. [Method to Run](#2-method-to-run)
3. [Database Schema & Queries](#3-database-schema--queries)
4. [Function & Variable Descriptions](#4-function--variable-descriptions)
5. [Setup Instructions](#5-setup-instructions)

---

## 1. Project Overview & Features

### Core Hotel Operations Added
- **Staff Login System**: Enforces role-based permissions (Admin vs Receptionist).
- **Executive Dashboard**: Provides live analytics like Occupancy Rate and Revenue.
- **Invoice & Bill Generation (PDF)**: Export professional printable PDFs via `iTextPDF` upon checkout.
- **Booking History Archiving**: Moves checked-out guests into a historical log instead of deleting.
- **Room Maintenance Mode**: Track rooms that are under repair.
- **Customer Notes**: Append long-form free text to any registered visitor.
- **Booking Conflict Prevention**: Validates overlapping check-in/out date ranges.

### The UI Design (Oberoi Style)
- **Palette**: `#FAFAFA` (Base), `#FCFBF7` (Cards), `#D4AF37` (Gold accents), `#222222` (Text).
- **Typography**: Playfair Display.

---

## 2. Method to Run

Because this project uses JavaFX and Maven, all dependencies (including `Gson` and `iTextPDF`) are handled automatically. 

### Step 1: Provide Credentials
1. Edit the `.env` file in the root directory.
2. Insert your Supabase details:
```
SUPABASE_URL=https://your-project.supabase.co
SUPABASE_KEY=your-anon-api-key
```

### Step 2: Run via Maven
Open your terminal (PowerShell, Command Prompt, or Bash) in the project directory:

```bash
# This cleans, compiles, downloads dependencies, and launches the UI
mvn clean compile javafx:run
```

---

## 3. Database Schema & Queries

The backend maps strictly to the Supabase REST API. You must execute this entire block inside your Supabase SQL Editor.

```sql
-- 1. Create Base Tables
CREATE TABLE rooms (
    id UUID DEFAULT uuid_generate_v4() PRIMARY KEY,
    room_number INT NOT NULL UNIQUE,
    type TEXT NOT NULL,
    price NUMERIC(10, 2) NOT NULL,
    status TEXT DEFAULT 'Available' -- 'Available', 'Booked', 'Maintenance'
);

CREATE TABLE customers (
    id UUID DEFAULT uuid_generate_v4() PRIMARY KEY,
    name TEXT NOT NULL,
    phone TEXT NOT NULL,
    notes TEXT DEFAULT ''
);

CREATE TABLE bookings (
    id UUID DEFAULT uuid_generate_v4() PRIMARY KEY,
    customer_id UUID REFERENCES customers(id),
    room_id UUID REFERENCES rooms(id),
    customer_name TEXT,
    room_number INT,
    check_in DATE NOT NULL,
    check_out DATE NOT NULL
);

-- 2. Create Booking History
CREATE TABLE booking_history (
    id UUID DEFAULT uuid_generate_v4() PRIMARY KEY,
    original_booking_id UUID,
    customer_name TEXT,
    room_number INT,
    check_in DATE,
    check_out DATE,
    bill_amount NUMERIC(10, 2) DEFAULT 0.00,
    archived_at TIMESTAMP DEFAULT now()
);

-- 3. Create Staff Table
CREATE TABLE staff (
    id UUID DEFAULT uuid_generate_v4() PRIMARY KEY,
    username TEXT NOT NULL UNIQUE,
    password TEXT NOT NULL, 
    role TEXT NOT NULL
);

-- 4. Initial Seed Data
INSERT INTO staff (username, password, role) VALUES ('admin', 'admin123', 'Admin');
INSERT INTO staff (username, password, role) VALUES ('desk', 'desk123', 'Receptionist');

ALTER TABLE rooms ENABLE ROW LEVEL SECURITY;
ALTER TABLE customers ENABLE ROW LEVEL SECURITY;
ALTER TABLE bookings ENABLE ROW LEVEL SECURITY;
ALTER TABLE booking_history ENABLE ROW LEVEL SECURITY;
ALTER TABLE staff ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Allow all rooms" ON rooms FOR ALL USING (true);
CREATE POLICY "Allow all customers" ON customers FOR ALL USING (true);
CREATE POLICY "Allow all bookings" ON bookings FOR ALL USING (true);
CREATE POLICY "Allow all booking_history" ON booking_history FOR ALL USING (true);
CREATE POLICY "Allow read staff" ON staff FOR SELECT USING (true);
```

---

## 4. Function & Variable Descriptions

### Models

| Model | Variables | Description |
|---|---|---|
| `Room` | `id`, `roomNumber`, `roomType`, `pricePerDay`, `status` | Maps to hotel rooms. Status is a String mapping to "Available", "Booked", or "Maintenance". |
| `Customer` | `id`, `name`, `contactNumber`, `notes`, `assignedRoomNumber` | Holds guest information including a free-field `notes` input. |
| `Booking` | `id`, `customerId`, `roomId`, `checkInDate`, `checkOutDate` | Maps active reservations linking a room and a customer. |
| `BookingHistory` | `id`, `originalBookingId`, `billAmount`, `archivedAt` | Immutable record representing a past stay and the final paid invoice. |
| `Staff` | `id`, `username`, `role` | Represents global users logging into the system ("Admin" vs "Receptionist"). |

### Core `SupabaseService.java` Methods

| Function | Parameters | Return | Description |
|---|---|---|---|
| `loadConfig()` | None | `void` | Parses the local `.env` file to retrieve `SUPABASE_URL` and `SUPABASE_KEY`. |
| `fetchRooms()` | None | `List<Room>` | Sends a `GET` request to `/rest/v1/rooms` and parses the JSON using Gson. |
| `authenticate()` | `String user, String pass` | `Staff` | Formats a secure GET request filtering by credentials. Returns Staff object if valid. |
| `insertBooking()` | `Booking b` | `void` | Maps the local Booking variables into a JSON Map and `POST`s to the API. |
| `updateRoom()` | `Room r` | `void` | Issues a `PATCH` request to Supabase to update room pricing or Maintenance status. |

### PDF `InvoiceService.java` (iText Integration)

| Function | Parameters | Return | Description |
| `generateInvoice()` | `BookingHistory bh` | `boolean` | Initiates the iText Document API to write a physical PDF to the Desktop with formatted tables and totals. |

---

## 5. Multithreading & Synchronization

To ensure a highly responsive and freeze-free user interface, the application integrates modern Java concurrency tools:

### Multithreading
- **Asynchronous Data Refresh:** The `HotelService.refreshData()` method offloads heavy HTTP calls (fetching rooms, customers, bookings, history, and staff) from the JavaFX UI thread to background worker threads.
- **Concurrent Execution:** It uses `CompletableFuture.supplyAsync()` to dispatch the 5 cloud API data requests *simultaneously*. This massively improves sync performance, as the wait time is determined by the longest single request, rather than the sequential sum.
- **Asynchronous Login:** The `LoginView` wraps the `SupabaseService.authenticate()` logic within a `CompletableFuture`. This ensures the application window remains active and can render loading text updates ("Authenticating...") without freezing.

### Synchronization
- **Thread-safe Singleton:** `HotelService.getInstance()` implements the "Double-Checked Locking" pattern. The `instance` is marked as `volatile` and safeguarded closely by a `synchronized (HotelService.class)` block, preventing race conditions or duplicated state when several background actions attempt to retrieve the service concurrently.
- **Atomic Concurrency Locks:** `refreshData()` uses an `AtomicBoolean` (`isRefreshing`) to ensure that a second background data fetch does not overlap if the first one is running slowly due to network lag. This lock offers safe, wait-free thread coordination.
- **UI Thread Handoff:** Background network threads delegate structural state updates (like modifying JavaFX `ObservableList` items or re-enabling an interface button) to the application thread using `Platform.runLater()`. This strict synchronization is the prescribed way to prevent cross-thread UI violations.
