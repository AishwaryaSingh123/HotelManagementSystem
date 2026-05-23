package model;

import javafx.beans.property.*;

public class Customer {
    private final StringProperty id;
    private final StringProperty name;
    private final StringProperty contactNumber;
    private final StringProperty notes;
    private final IntegerProperty assignedRoomNumber;

    public Customer(String id, String name, String contact, String notes, int assignedRoom) {
        this.id = new SimpleStringProperty(id);
        this.name = new SimpleStringProperty(name);
        this.contactNumber = new SimpleStringProperty(contact);
        this.notes = new SimpleStringProperty(notes);
        this.assignedRoomNumber = new SimpleIntegerProperty(assignedRoom);
    }

    public String getId() { return id.get(); }
    public String getName() { return name.get(); }
    public String getContactNumber() { return contactNumber.get(); }
    public String getNotes() { return notes.get(); }
    public int getAssignedRoomNumber() { return assignedRoomNumber.get(); }

    public void setAssignedRoomNumber(int roomNumber) { this.assignedRoomNumber.set(roomNumber); }
    public void setNotes(String notes) { this.notes.set(notes); }

    public StringProperty nameProperty() { return name; }
    public StringProperty contactNumberProperty() { return contactNumber; }
    public StringProperty notesProperty() { return notes; }
    public IntegerProperty assignedRoomNumberProperty() { return assignedRoomNumber; }
}
