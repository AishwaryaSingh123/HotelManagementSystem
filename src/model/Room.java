package model;

import javafx.beans.property.*;

public class Room {
    private final StringProperty id;
    private final IntegerProperty roomNumber;
    private final StringProperty roomType;
    private final DoubleProperty pricePerDay;
    private final StringProperty status; // "Available", "Booked", "Maintenance"

    public Room(String id, int roomNumber, String roomType, double pricePerDay, String status) {
        this.id = new SimpleStringProperty(id);
        this.roomNumber = new SimpleIntegerProperty(roomNumber);
        this.roomType = new SimpleStringProperty(roomType);
        this.pricePerDay = new SimpleDoubleProperty(pricePerDay);
        this.status = new SimpleStringProperty(status);
    }

    public String getId() { return id.get(); }
    public int getRoomNumber() { return roomNumber.get(); }
    public String getRoomType() { return roomType.get(); }
    public double getPricePerDay() { return pricePerDay.get(); }
    public String getStatus() { return status.get(); }

    public void setStatus(String status) { this.status.set(status); }
    public void setPricePerDay(double price) { this.pricePerDay.set(price); }
    public void setRoomType(String type) { this.roomType.set(type); }

    public IntegerProperty roomNumberProperty() { return roomNumber; }
    public StringProperty roomTypeProperty() { return roomType; }
    public DoubleProperty pricePerDayProperty() { return pricePerDay; }
    public StringProperty statusProperty() { return status; }
}
