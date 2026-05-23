package model;

import javafx.beans.property.*;

public class BookingHistory {
    private final StringProperty id;
    private final StringProperty originalBookingId;
    private final StringProperty customerName;
    private final IntegerProperty roomNumber;
    private final StringProperty roomType;
    private final StringProperty checkInDate;
    private final StringProperty checkOutDate;
    private final DoubleProperty billAmount;
    private final StringProperty archivedAt;

    public BookingHistory(String id, String originalBookingId, String customerName, int roomNumber,
                          String roomType, String checkInDate, String checkOutDate, double billAmount, String archivedAt) {
        this.id = new SimpleStringProperty(id);
        this.originalBookingId = new SimpleStringProperty(originalBookingId);
        this.customerName = new SimpleStringProperty(customerName);
        this.roomNumber = new SimpleIntegerProperty(roomNumber);
        this.roomType = new SimpleStringProperty(roomType != null ? roomType : "Unknown");
        this.checkInDate = new SimpleStringProperty(checkInDate);
        this.checkOutDate = new SimpleStringProperty(checkOutDate);
        this.billAmount = new SimpleDoubleProperty(billAmount);
        this.archivedAt = new SimpleStringProperty(archivedAt);
    }

    public String getId() { return id.get(); }
    public String getOriginalBookingId() { return originalBookingId.get(); }
    public String getCustomerName() { return customerName.get(); }
    public int getRoomNumber() { return roomNumber.get(); }
    public String getRoomType() { return roomType.get(); }
    public String getCheckInDate() { return checkInDate.get(); }
    public String getCheckOutDate() { return checkOutDate.get(); }
    public double getBillAmount() { return billAmount.get(); }
    public String getArchivedAt() { return archivedAt.get(); }

    public StringProperty idProperty() { return id; }
    public StringProperty customerNameProperty() { return customerName; }
    public IntegerProperty roomNumberProperty() { return roomNumber; }
    public StringProperty roomTypeProperty() { return roomType; }
    public StringProperty checkInDateProperty() { return checkInDate; }
    public StringProperty checkOutDateProperty() { return checkOutDate; }
    public DoubleProperty billAmountProperty() { return billAmount; }
    public StringProperty archivedAtProperty() { return archivedAt; }
}
