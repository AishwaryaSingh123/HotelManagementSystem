package model;

import javafx.beans.property.*;

public class Staff {
    private final StringProperty id;
    private final StringProperty username;
    private final StringProperty role;

    public Staff(String id, String username, String role) {
        this.id = new SimpleStringProperty(id);
        this.username = new SimpleStringProperty(username);
        this.role = new SimpleStringProperty(role);
    }

    public String getId() { return id.get(); }
    public String getUsername() { return username.get(); }
    public String getRole() { return role.get(); }

    public StringProperty usernameProperty() { return username; }
    public StringProperty roleProperty() { return role; }
}
