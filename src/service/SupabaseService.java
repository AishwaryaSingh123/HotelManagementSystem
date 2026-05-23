package service;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import model.*;

import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.util.*;

public class SupabaseService {

    public static final boolean USE_SUPABASE = true;

    private static String SUPABASE_URL;
    private static String SUPABASE_KEY;
    private static final HttpClient HTTP_CLIENT = HttpClient.newHttpClient();
    private static final Gson GSON = new Gson();

    static {
        if (USE_SUPABASE) {
            loadConfig();
        }
    }

    private static void loadConfig() {
        try {
            Path envPath = Paths.get(".env");
            Properties props = new Properties();
            props.load(Files.newBufferedReader(envPath));
            SUPABASE_URL = props.getProperty("SUPABASE_URL", "").trim();
            SUPABASE_KEY = props.getProperty("SUPABASE_KEY", "").trim();
        } catch (Exception e) {
            System.err.println("Could not load .env file: " + e.getMessage());
        }
    }

    private static String get(String table) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(SUPABASE_URL + "/rest/v1/" + table + "?select=*"))
                .header("apikey", SUPABASE_KEY)
                .header("Authorization", "Bearer " + SUPABASE_KEY)
                .GET().build();
        return HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString()).body();
    }

    private static String post(String table, String json) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(SUPABASE_URL + "/rest/v1/" + table))
                    .header("apikey", SUPABASE_KEY)
                    .header("Authorization", "Bearer " + SUPABASE_KEY)
                    .header("Content-Type", "application/json")
                    .header("Prefer", "return=representation")
                    .POST(HttpRequest.BodyPublishers.ofString(json)).build();
            HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 400) {
                System.err.println("[ERROR] POST to " + table + " failed (" + response.statusCode() + "): " + response.body());
                return null;
            }
            return response.body();
        } catch (Exception e) {
            System.err.println("[ERROR] POST to " + table + " failed: " + e.getMessage());
            return null;
        }
    }

    private static String patch(String table, String id, String json) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(SUPABASE_URL + "/rest/v1/" + table + "?id=eq." + id))
                    .header("apikey", SUPABASE_KEY)
                    .header("Authorization", "Bearer " + SUPABASE_KEY)
                    .header("Content-Type", "application/json")
                    .header("Prefer", "return=representation")
                    .method("PATCH", HttpRequest.BodyPublishers.ofString(json)).build();
            HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 400) {
                System.err.println("[ERROR] PATCH " + id + " in " + table + " failed (" + response.statusCode() + "): " + response.body());
                return null;
            }
            return response.body();
        } catch (Exception e) {
            System.err.println("[ERROR] PATCH to " + table + " failed: " + e.getMessage());
            return null;
        }
    }

    private static void delete(String table, String id) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(SUPABASE_URL + "/rest/v1/" + table + "?id=eq." + id))
                    .header("apikey", SUPABASE_KEY)
                    .header("Authorization", "Bearer " + SUPABASE_KEY)
                    .DELETE().build();
            HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 400) {
                System.err.println("[ERROR] DELETE " + id + " from " + table + " failed (" + response.statusCode() + "): " + response.body());
            }
        } catch (Exception e) {
            System.err.println("[ERROR] DELETE from " + table + " failed: " + e.getMessage());
        }
    }

    // -- Fetch All Data --
    /** Safely parse a double from either a Number or a String (Supabase returns NUMERIC as string). */
    private static double safeDouble(Object val) {
        if (val == null) return 0.0;
        if (val instanceof Number) return ((Number) val).doubleValue();
        try { 
            String s = val.toString().trim().replace(",", "");
            return Double.parseDouble(s); 
        } catch (Exception e) { 
            System.err.println("[DEBUG] safeDouble parse failed for: " + val);
            return 0.0; 
        }
    }

    /** Safely parse an int from either a Number or a String. */
    private static int safeInt(Object val) {
        if (val == null) return 0;
        if (val instanceof Number) return ((Number) val).intValue();
        try { return Integer.parseInt(val.toString().split("\\.")[0]); } catch (Exception e) { return 0; }
    }

    public static List<Room> fetchRooms() {
        try {
            String json = get("rooms");
            if (json == null || json.trim().startsWith("{")) {
                System.err.println("[ERROR] fetchRooms: got error response. Response: " + json);
                return new ArrayList<>();
            }

            List<Map<String, Object>> map = GSON.fromJson(json, new TypeToken<List<Map<String, Object>>>(){}.getType());
            List<Room> rooms = new ArrayList<>();
            if (map == null) return new ArrayList<>();

            for (Map<String, Object> m : map) {
                try {
                    int roomNum = safeInt(m.get("room_number"));
                    double price = safeDouble(m.get("price_per_day"));
                    String type = m.get("room_type") != null ? m.get("room_type").toString() : "Unknown";
                    String status = m.get("status") != null ? m.get("status").toString() : "Available";
                    String id = m.get("id") != null ? m.get("id").toString() : "";
                    rooms.add(new Room(id, roomNum, type, price, status));
                } catch (Exception rowEx) {
                    System.err.println("[WARN] Skipping room row: " + m + " -> " + rowEx.getMessage());
                }
            }
            return rooms;
        } catch (Exception e) {
            System.err.println("[ERROR] fetchRooms failed: " + e.getMessage());
            return new ArrayList<>();
        }
    }


    /** Lookup the room type for a single room number directly from Supabase (used for pie chart fallback). */
    public static String fetchRoomTypeByNumber(int roomNumber) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(SUPABASE_URL + "/rest/v1/rooms?room_number=eq." + roomNumber + "&select=room_type"))
                    .header("apikey", SUPABASE_KEY)
                    .header("Authorization", "Bearer " + SUPABASE_KEY)
                    .GET().build();
            String json = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString()).body();
            List<Map<String, Object>> map = GSON.fromJson(json, new TypeToken<List<Map<String, Object>>>(){}.getType());
            if (!map.isEmpty() && map.get(0).get("room_type") != null) {
                return (String) map.get(0).get("room_type");
            }
        } catch (Exception ignored) {}
        return "Unknown";
    }

    public static List<Customer> fetchCustomers() {
        try {
            String json = get("customers");
            List<Map<String, Object>> map = GSON.fromJson(json, new TypeToken<List<Map<String, Object>>>(){}.getType());
            List<Customer> customers = new ArrayList<>();
            for (Map<String, Object> m : map) {
                customers.add(new Customer(
                    m.get("id").toString(),
                    (String) m.get("name"),
                    (String) m.get("contact_number"),
                    m.get("notes") != null ? (String) m.get("notes") : "",
                    -1
                ));
            }
            return customers;
        } catch (Exception e) { return new ArrayList<>(); }
    }

    public static List<Booking> fetchBookings() {
        try {
            String json = get("bookings");
            List<Map<String, Object>> map = GSON.fromJson(json, new TypeToken<List<Map<String, Object>>>(){}.getType());
            List<Booking> bookings = new ArrayList<>();
            for (Map<String, Object> m : map) {
                try {
                    bookings.add(new Booking(
                        m.get("id").toString(),
                        m.get("customer_id").toString(),
                        m.get("room_id").toString(),
                        (String) m.get("customer_name"),
                        safeInt(m.get("room_number")),
                        (String) m.get("check_in"),
                        (String) m.get("check_out")
                    ));
                } catch (Exception ignored) {}
            }
            return bookings;
        } catch (Exception e) { return new ArrayList<>(); }
    }

    public static List<BookingHistory> fetchHistory() {
        try {
            String json = get("booking_history");
            List<Map<String, Object>> map = GSON.fromJson(json, new TypeToken<List<Map<String, Object>>>(){}.getType());
            List<BookingHistory> history = new ArrayList<>();
            if (map == null) return history;
            for (Map<String, Object> m : map) {
                try {
                    history.add(new BookingHistory(
                        m.get("id") != null ? m.get("id").toString() : null,
                        null, // Not in DB schema
                        m.get("customer_name") != null ? m.get("customer_name").toString() : "",
                        safeInt(m.get("room_number")),
                        m.get("room_type") != null ? m.get("room_type").toString() : "Unknown",
                        m.get("check_in") != null ? m.get("check_in").toString() : "",
                        m.get("check_out") != null ? m.get("check_out").toString() : "",
                        safeDouble(m.get("bill_amount")),
                        m.get("archived_at") != null ? m.get("archived_at").toString() : ""
                    ));
                } catch (Exception ignored) {
                    System.err.println("[WARN] Skipping history row: " + m);
                }
            }
            return history;
        } catch (Exception e) { return new ArrayList<>(); }
    }


    public static List<Staff> fetchStaff() {
        try {
            String json = get("staff");
            List<Map<String, Object>> map = GSON.fromJson(json, new TypeToken<List<Map<String, Object>>>(){}.getType());
            List<Staff> staff = new ArrayList<>();
            for (Map<String, Object> m : map) {
                staff.add(new Staff(
                    m.get("id").toString(),
                    (String) m.get("username"),
                    (String) m.get("role")
                ));
            }
            return staff;
        } catch (Exception e) { return new ArrayList<>(); }
    }
    
    // Auth Check
    public static Staff authenticate(String username, String password) {
        try {
            String query = "staff?username=eq." + username + "&password=eq." + password + "&select=*";
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(SUPABASE_URL + "/rest/v1/" + query))
                    .header("apikey", SUPABASE_KEY)
                    .header("Authorization", "Bearer " + SUPABASE_KEY)
                    .GET().build();
            String json = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString()).body();
            List<Map<String, Object>> map = GSON.fromJson(json, new TypeToken<List<Map<String, Object>>>(){}.getType());
            if (!map.isEmpty()) {
                return new Staff((String) map.get(0).get("id"), (String) map.get(0).get("username"), (String) map.get(0).get("role"));
            }
        } catch (Exception ignored) {}
        return null;
    }

    // Mutations
    public static void updateRoom(Room r) {
        Map<String, Object> data = new HashMap<>();
        data.put("price_per_day", r.getPricePerDay());
        data.put("status", r.getStatus());
        data.put("room_type", r.getRoomType());
        data.put("is_available", r.getStatus().equalsIgnoreCase("Available"));
        patch("rooms", r.getId(), GSON.toJson(data));
    }
    public static void insertRoom(Room r) {
        Map<String, Object> data = new HashMap<>();
        data.put("room_number", r.getRoomNumber());
        data.put("price_per_day", r.getPricePerDay());
        data.put("status", r.getStatus());
        data.put("room_type", r.getRoomType());
        data.put("is_available", r.getStatus().equalsIgnoreCase("Available"));
        post("rooms", GSON.toJson(data));
    }
    public static void updateCustomerNotes(String id, String notes) {
        Map<String, String> data = new HashMap<>(); data.put("notes", notes);
        patch("customers", id, GSON.toJson(data));
    }
    public static String insertCustomer(String name, String contact) {
        Map<String, String> data = new HashMap<>(); data.put("name", name); data.put("contact_number", contact);
        String res = post("customers", GSON.toJson(data));
        if (res != null) {
            List<Map<String, Object>> map = GSON.fromJson(res, new TypeToken<List<Map<String, Object>>>(){}.getType());
            if (!map.isEmpty()) return (String) map.get(0).get("id");
        }
        return null;
    }
    public static String insertBooking(Booking b) {
        Map<String, Object> data = new HashMap<>();
        data.put("customer_id", b.getCustomerId()); data.put("room_id", b.getRoomId());
        data.put("customer_name", b.getCustomerName()); data.put("room_number", b.getRoomNumber());
        data.put("check_in", b.getCheckInDate()); data.put("check_out", b.getCheckOutDate());
        String res = post("bookings", GSON.toJson(data));
        if (res != null) {
            List<Map<String, Object>> map = GSON.fromJson(res, new TypeToken<List<Map<String, Object>>>(){}.getType());
            if (!map.isEmpty()) return (String) map.get(0).get("id");
        }
        return null;
    }
    public static void deleteBooking(String id) {
        delete("bookings", id);
    }
    public static void insertBookingHistory(BookingHistory bh) {
        Map<String, Object> data = new HashMap<>();
        data.put("customer_name", bh.getCustomerName()); data.put("room_number", bh.getRoomNumber());
        data.put("room_type", bh.getRoomType());
        data.put("check_in", bh.getCheckInDate()); data.put("check_out", bh.getCheckOutDate());
        data.put("bill_amount", bh.getBillAmount());
        data.put("archived_at", bh.getArchivedAt());
        post("booking_history", GSON.toJson(data));
    }
    
    // Admin Only Mutations
    public static void deleteRoom(String id) {
        delete("rooms", id);
    }
    public static void insertStaff(String user, String pass, String role) {
        Map<String, String> data = new HashMap<>();
        data.put("username", user); data.put("password", pass); data.put("role", role);
        post("staff", GSON.toJson(data));
    }
    public static void deleteStaff(String id) {
        delete("staff", id);
    }
}
