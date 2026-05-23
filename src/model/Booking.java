package model;

import javafx.beans.property.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class Booking {
    private final StringProperty id;
    private final StringProperty customerId;
    private final StringProperty roomId;
    private final StringProperty customerName;
    private final IntegerProperty roomNumber;
    private final StringProperty checkInDate;
    private final StringProperty checkOutDate;

    public Booking(String id, String customerId, String roomId, String customerName, int roomNumber, String checkIn, String checkOut) {
        this.id = new SimpleStringProperty(id);
        this.customerId = new SimpleStringProperty(customerId);
        this.roomId = new SimpleStringProperty(roomId);
        this.customerName = new SimpleStringProperty(customerName);
        this.roomNumber = new SimpleIntegerProperty(roomNumber);
        this.checkInDate = new SimpleStringProperty(checkIn);
        this.checkOutDate = new SimpleStringProperty(checkOut);
    }

    public String getId() { return id.get(); }
    public String getCustomerId() { return customerId.get(); }
    public String getRoomId() { return roomId.get(); }
    public String getCustomerName() { return customerName.get(); }
    public int getRoomNumber() { return roomNumber.get(); }
    public String getCheckInDate() { return checkInDate.get(); }
    public String getCheckOutDate() { return checkOutDate.get(); }

    public StringProperty idProperty() { return id; }
    public StringProperty customerNameProperty() { return customerName; }
    public IntegerProperty roomNumberProperty() { return roomNumber; }
    public StringProperty checkInDateProperty() { return checkInDate; }
    public StringProperty checkOutDateProperty() { return checkOutDate; }
}
