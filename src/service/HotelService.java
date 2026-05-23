package service;

import javafx.beans.property.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import model.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.stream.Collectors;

public class HotelService {

    private static volatile HotelService instance;
    private final java.util.concurrent.atomic.AtomicBoolean isRefreshing = new java.util.concurrent.atomic.AtomicBoolean(false);
    private Staff currentUser;

    public static HotelService getInstance() {
        if (instance == null) {
            synchronized (HotelService.class) {
                if (instance == null) {
                    instance = new HotelService();
                }
            }
        }
        return instance;
    }

    private HotelService() {
        refreshData();
        startAutoRefresh(5);
    }

    private final ObservableList<Room> rooms = FXCollections.observableArrayList();
    private final ObservableList<Customer> customers = FXCollections.observableArrayList();
    private final ObservableList<Booking> bookings = FXCollections.observableArrayList();
    private final ObservableList<BookingHistory> history = FXCollections.observableArrayList();
    private final ObservableList<Staff> staffMembers = FXCollections.observableArrayList();

    // Stats Properties for Dynamic Dashboard
    private final DoubleProperty totalRevenue = new SimpleDoubleProperty(0);
    private final IntegerProperty occupancyRate = new SimpleIntegerProperty(0);
    private final LongProperty checkoutsToday = new SimpleLongProperty(0);
    private final LongProperty checkoutsTomorrow = new SimpleLongProperty(0);

    public void refreshData() {
        if (!isRefreshing.compareAndSet(false, true)) {
            return; // Data refresh is already in progress, prevent overlapping execution
        }

        java.util.concurrent.CompletableFuture.runAsync(() -> {
            try {
                // Fetch all data concurrently using multithreading
                java.util.concurrent.CompletableFuture<java.util.List<Room>> roomsFuture = java.util.concurrent.CompletableFuture.supplyAsync(SupabaseService::fetchRooms);
                java.util.concurrent.CompletableFuture<java.util.List<Customer>> customersFuture = java.util.concurrent.CompletableFuture.supplyAsync(SupabaseService::fetchCustomers);
                java.util.concurrent.CompletableFuture<java.util.List<Booking>> bookingsFuture = java.util.concurrent.CompletableFuture.supplyAsync(SupabaseService::fetchBookings);
                java.util.concurrent.CompletableFuture<java.util.List<BookingHistory>> historyFuture = java.util.concurrent.CompletableFuture.supplyAsync(SupabaseService::fetchHistory);
                java.util.concurrent.CompletableFuture<java.util.List<Staff>> staffFuture = java.util.concurrent.CompletableFuture.supplyAsync(SupabaseService::fetchStaff);

                // Wait for all worker threads to finish
                java.util.concurrent.CompletableFuture.allOf(roomsFuture, customersFuture, bookingsFuture, historyFuture, staffFuture).join();

                java.util.List<Room> newRooms = roomsFuture.join();
                java.util.List<Customer> newCustomers = customersFuture.join();
                java.util.List<Booking> newBookings = bookingsFuture.join();
                java.util.List<BookingHistory> newHistory = historyFuture.join();
                java.util.List<Staff> newStaff = staffFuture.join();

                // Synchronize data update back to the JavaFX Application Thread
                javafx.application.Platform.runLater(() -> {
                    rooms.setAll(newRooms);
                    customers.setAll(newCustomers);
                    bookings.setAll(newBookings);
                    history.setAll(newHistory);
                    staffMembers.setAll(newStaff);
                    
                    // Auto-cleanup: remove bookings past their checkout date (older than today)
                    String today = LocalDate.now().format(DateTimeFormatter.ISO_DATE);
                    String yesterday = LocalDate.now().minusDays(1).format(DateTimeFormatter.ISO_DATE);
                    bookings.removeIf(b -> {
                        if (b.getCheckOutDate() != null && b.getCheckOutDate().compareTo(yesterday) <= 0) {
                            // Silently clean up from Supabase too
                            SupabaseService.deleteBooking(b.getId());
                            // Free the room if it's still marked booked
                            rooms.stream().filter(r -> r.getRoomNumber() == b.getRoomNumber()).findFirst()
                                .ifPresent(r -> { r.setStatus("Available"); SupabaseService.updateRoom(r); });
                            return true;
                        }
                        return false;
                    });

                    // Update stats
                    totalRevenue.set(history.stream().mapToDouble(BookingHistory::getBillAmount).sum());
                    
                    if (!rooms.isEmpty()) {
                        long booked = rooms.stream().filter(r -> "Booked".equals(r.getStatus())).count();
                        occupancyRate.set((int) ((booked * 100.0) / rooms.size()));
                    } else {
                        occupancyRate.set(0);
                    }

                    String tomorrow = LocalDate.now().plusDays(1).format(DateTimeFormatter.ISO_DATE);
                    checkoutsToday.set(bookings.stream().filter(b -> today.equals(b.getCheckOutDate())).count());
                    checkoutsTomorrow.set(bookings.stream().filter(b -> tomorrow.equals(b.getCheckOutDate())).count());
                });
            } finally {
                // Release the synchronization lock
                isRefreshing.set(false);
            }
        });
    }

    public DoubleProperty totalRevenueProperty() { return totalRevenue; }
    public IntegerProperty occupancyRateProperty() { return occupancyRate; }
    public LongProperty checkoutsTodayProperty() { return checkoutsToday; }
    public LongProperty checkoutsTomorrowProperty() { return checkoutsTomorrow; }

    public ObservableList<Room> getRooms() { return rooms; }
    public ObservableList<Customer> getCustomers() { return customers; }
    public ObservableList<Booking> getBookings() { return bookings; }
    public ObservableList<BookingHistory> getHistory() { return history; }
    public ObservableList<Staff> getAllStaff() { return staffMembers; }

    public void startAutoRefresh(int intervalSeconds) {
        javafx.animation.Timeline timeline = new javafx.animation.Timeline(
            new javafx.animation.KeyFrame(javafx.util.Duration.seconds(intervalSeconds), e -> refreshData())
        );
        timeline.setCycleCount(javafx.animation.Timeline.INDEFINITE);
        timeline.play();
    }

    public void setCurrentUser(Staff staff) { this.currentUser = staff; }
    public Staff getCurrentUser() { return currentUser; }

    // Dashboard Analytics
    public double getTotalRevenue() {
        return history.stream().mapToDouble(BookingHistory::getBillAmount).sum();
    }
    public int getOccupancyRate() {
        if (rooms.isEmpty()) return 0;
        long booked = rooms.stream().filter(r -> "Booked".equals(r.getStatus())).count();
        return (int) ((booked * 100.0) / rooms.size());
    }
    public long getCheckoutsToday() {
        String today = LocalDate.now().format(DateTimeFormatter.ISO_DATE);
        return bookings.stream().filter(b -> today.equals(b.getCheckOutDate())).count();
    }

    // Room Operations
    public boolean addRoom(int roomNumber, String type, double price) {
        if (rooms.stream().anyMatch(r -> r.getRoomNumber() == roomNumber)) return false;
        Room r = new Room(null, roomNumber, type, price, "Available");
        SupabaseService.insertRoom(r);
        refreshData();
        return true;
    }

    public void updateRoom(Room room, String type, double price, String status) {
        room.setRoomType(type);
        room.setPricePerDay(price);
        room.setStatus(status);
        SupabaseService.updateRoom(room);
        refreshData();
    }

    public ObservableList<Room> filterRooms(String typeFilter, String statusFilter) {
        return rooms.stream()
                .filter(r -> "All".equals(typeFilter) || r.getRoomType().equals(typeFilter))
                .filter(r -> "All".equals(statusFilter) || r.getStatus().equals(statusFilter))
                .collect(Collectors.toCollection(FXCollections::observableArrayList));
    }

    // Customer Operations
    public void addCustomer(String name, String contact, String notes) {
        String id = SupabaseService.insertCustomer(name, contact);
        if (id != null) {
            SupabaseService.updateCustomerNotes(id, notes);
        }
        refreshData();
    }

    public void updateCustomerNotes(String id, String notes) {
        SupabaseService.updateCustomerNotes(id, notes);
        refreshData();
    }

    // Booking Operations
    public String bookRoom(String customerName, int roomNumber, LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null || checkOut == null) return "Invalid dates selected.";
        if (!checkOut.isAfter(checkIn)) return "Check-out must be after check-in.";

        Optional<Room> roomOpt = rooms.stream().filter(r -> r.getRoomNumber() == roomNumber).findFirst();
        if (roomOpt.isEmpty()) return "Room not found.";
        
        Optional<Customer> custOpt = customers.stream().filter(c -> c.getName().equals(customerName)).findFirst();
        if (custOpt.isEmpty()) return "Customer not found.";

        // Overlap Prevention
        boolean overlaps = bookings.stream().filter(b -> b.getRoomNumber() == roomNumber).anyMatch(b -> {
            LocalDate bIn = LocalDate.parse(b.getCheckInDate());
            LocalDate bOut = LocalDate.parse(b.getCheckOutDate());
            return checkIn.isBefore(bOut) && checkOut.isAfter(bIn);
        });
        if (overlaps) return "Room is already booked during these dates.";

        Room r = roomOpt.get();
        Customer c = custOpt.get();

        Booking b = new Booking(null, c.getId(), r.getId(), c.getName(), r.getRoomNumber(), 
                checkIn.format(DateTimeFormatter.ISO_DATE), checkOut.format(DateTimeFormatter.ISO_DATE));
        
        String bId = SupabaseService.insertBooking(b);
        if (bId != null) {
            // Success
            r.setStatus("Booked");
            SupabaseService.updateRoom(r);
            refreshData();
            return "SUCCESS";
        }
        return "ERROR: Server rejected booking. Check logs.";
    }

    public String checkoutBooking(Booking booking) {
        long nights = (long) Math.max(1, java.time.temporal.ChronoUnit.DAYS.between(
            LocalDate.parse(booking.getCheckInDate()), LocalDate.parse(booking.getCheckOutDate())));
        
        Optional<Room> roomOpt = rooms.stream().filter(r -> r.getRoomNumber() == booking.getRoomNumber()).findFirst();
        Optional<Customer> custOpt = customers.stream().filter(c -> c.getId().equals(booking.getCustomerId())).findFirst();
        
        double price = roomOpt.isPresent() ? roomOpt.get().getPricePerDay() : 0.0;
        double totalBill = nights * price * 1.12; // 12% tax
        String roomType = roomOpt.isPresent() ? roomOpt.get().getRoomType() : "Unknown";
        String guestPhone = custOpt.isPresent() ? custOpt.get().getContactNumber() : "N/A";

        // Add to history
        BookingHistory bh = new BookingHistory(null, booking.getId(), booking.getCustomerName(),
                booking.getRoomNumber(), roomType, booking.getCheckInDate(), booking.getCheckOutDate(),
                totalBill, LocalDate.now().format(DateTimeFormatter.ISO_DATE));
        
        SupabaseService.insertBookingHistory(bh);
        SupabaseService.deleteBooking(booking.getId());

        // Generate PDF Invoice
        String pdfPath = InvoiceService.generateInvoice(bh);
        if (pdfPath != null) {
            System.out.println("[INFO] PDF Invoice generated at: " + pdfPath);
        }

        // Free room
        roomOpt.ifPresent(r -> {
            r.setStatus("Available");
            SupabaseService.updateRoom(r);
        });

        refreshData();
        
        // Return summary for UI Alert
        return String.format(
            "--- INVOICE SUMMARY ---\n\n" +
            "Guest Name: %s\n" +
            "Phone Number: %s\n" +
            "Room Number: %d (%s)\n" +
            "Stay Period: %s to %s\n" +
            "Duration: %d nights\n\n" +
            "Price per Day: $%.2f\n" +
            "Taxes (12%%): $%.2f\n" +
            "----------------------------\n" +
            "TOTAL BILL: $%.2f\n" +
            "----------------------------\n\n" +
            "Invoice PDF saved to:\n" + pdfPath,
            booking.getCustomerName(), guestPhone, booking.getRoomNumber(), roomType,
            booking.getCheckInDate(), booking.getCheckOutDate(), nights,
            price, (totalBill - (nights * price)), totalBill
        );
    }

    // Admin Center Operations
    public void deleteRoom(Room r) {
        SupabaseService.deleteRoom(r.getId());
        refreshData();
    }

    public void addStaff(String user, String pass, String role) {
        SupabaseService.insertStaff(user, pass, role);
        refreshData();
    }

    public void removeStaff(Staff s) {
        SupabaseService.deleteStaff(s.getId());
        refreshData();
    }

    public java.util.Map<String, Double> getRevenueByRoomType() {
        // Room type is now stored directly in each booking_history record - no join needed
        java.util.Map<String, Double> result = new java.util.HashMap<>();
        for (BookingHistory bh : history) {
            String type = bh.getRoomType(); // uses stored value, never "Unknown"
            result.merge(type, bh.getBillAmount(), Double::sum);
        }
        return result;
    }
}
