package view;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.PieChart;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import model.*;
import service.HotelService;

import java.io.FileWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.stream.Collectors;

public class UIBuilder {

    private final HotelService hs = HotelService.getInstance();
    private final boolean isAdmin = hs.getCurrentUser() != null && hs.getCurrentUser().getRole().equals("Admin");

    // ── DASHBOARD ──────────────────────────────────────────────────────────
    public Tab buildDashboardTab() {
        Tab tab = new Tab("📊 Dashboard");
        tab.setClosable(false);

        Label title = new Label("Executive Overview");
        title.getStyleClass().add("section-title");

        HBox statsBox = new HBox(30);
        statsBox.setAlignment(Pos.CENTER_LEFT);

        VBox revCard = createStatCard("Total Revenue", "$0.00");
        VBox occCard = createStatCard("Occupancy Rate", "0%");
        VBox outCard = createStatCard("Checkouts Today", "0");
        VBox outTomCard = createStatCard("Checkouts Tomorrow", "0");

        // Bindings for Dynamic Updates
        Label revVal = (Label) revCard.getChildren().get(1);
        revVal.textProperty().bind(hs.totalRevenueProperty().asString("$%.2f"));
        
        Label occVal = (Label) occCard.getChildren().get(1);
        occVal.textProperty().bind(hs.occupancyRateProperty().asString("%d%%"));
        
        Label outVal = (Label) outCard.getChildren().get(1);
        outVal.textProperty().bind(hs.checkoutsTodayProperty().asString());

        Label outTomVal = (Label) outTomCard.getChildren().get(1);
        outTomVal.textProperty().bind(hs.checkoutsTomorrowProperty().asString());

        statsBox.getChildren().addAll(revCard, occCard, outCard, outTomCard);

        VBox layout = new VBox(25, title, statsBox, createRefreshBox());
        layout.setPadding(new Insets(30));
        tab.setContent(layout);
        return tab;
    }

    private HBox createRefreshBox() {
        Button refreshBtn = new Button("↻ Refresh All Data");
        refreshBtn.getStyleClass().add("btn-secondary");
        refreshBtn.setOnAction(e -> hs.refreshData());
        HBox box = new HBox(refreshBtn);
        box.setAlignment(Pos.CENTER_RIGHT);
        return box;
    }

    private VBox createStatCard(String title, String value) {
        VBox box = new VBox(10);
        box.getStyleClass().add("stat-card");
        box.setMinWidth(220);
        Label t = new Label(title); t.getStyleClass().add("stat-title");
        Label v = new Label(value); v.getStyleClass().add("stat-value");
        box.getChildren().addAll(t, v);
        return box;
    }

    // ── ROOMS ──────────────────────────────────────────────────────────────
    public Tab buildRoomsTab() {
        Tab tab = new Tab("🛏 Rooms");
        tab.setClosable(false);

        // Form
        GridPane form = new GridPane();
        form.setHgap(10); form.setVgap(10); form.setPadding(new Insets(10));
        
        TextField numField = new TextField(); numField.setPromptText("Room No.");
        ComboBox<String> typeBox = new ComboBox<>(FXCollections.observableArrayList("Single", "Double", "Deluxe"));
        TextField priceField = new TextField(); priceField.setPromptText("Price/Day");
        Button addBtn = new Button("➕ Add Room"); addBtn.getStyleClass().add("btn-primary");
        addBtn.setDisable(!isAdmin);

        form.add(new Label("Room No:"), 0, 0); form.add(numField, 1, 0);
        form.add(new Label("Type:"),    0, 1); form.add(typeBox, 1, 1);
        form.add(new Label("Price/Day:"),0, 2); form.add(priceField, 1, 2);
        form.add(addBtn, 1, 3);

        addBtn.setOnAction(e -> {
            try {
                hs.addRoom(Integer.parseInt(numField.getText()), typeBox.getValue(), Double.parseDouble(priceField.getText()));
                showAlert(Alert.AlertType.INFORMATION, "Success", "Room added.");
            } catch (Exception ex) { showAlert(Alert.AlertType.ERROR, "Error", "Invalid inputs."); }
        });

        // Table
        javafx.collections.transformation.FilteredList<Room> filteredRooms = new javafx.collections.transformation.FilteredList<>(hs.getRooms(), p -> true);
        TableView<Room> table = new TableView<>(filteredRooms);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        TableColumn<Room, Integer> cNum = new TableColumn<>("No."); cNum.setCellValueFactory(new PropertyValueFactory<>("roomNumber"));
        TableColumn<Room, String> cType = new TableColumn<>("Type"); cType.setCellValueFactory(new PropertyValueFactory<>("roomType"));
        TableColumn<Room, Double> cPrice = new TableColumn<>("Price"); cPrice.setCellValueFactory(new PropertyValueFactory<>("pricePerDay"));
        TableColumn<Room, String> cStat = new TableColumn<>("Status"); cStat.setCellValueFactory(new PropertyValueFactory<>("status"));
        
        table.getColumns().addAll(cNum, cType, cPrice, cStat);

        // Edit Mode
        Button editBtn = new Button("✏ Update Status"); editBtn.getStyleClass().add("btn-secondary");
        editBtn.setDisable(!isAdmin);
        editBtn.setOnAction(e -> {
            Room r = table.getSelectionModel().getSelectedItem();
            if (r != null) {
                ChoiceDialog<String> cd = new ChoiceDialog<>(r.getStatus(), "Available", "Booked", "Maintenance");
                cd.setTitle("Update Status"); cd.setHeaderText("Set status for Room " + r.getRoomNumber());
                cd.showAndWait().ifPresent(s -> { hs.updateRoom(r, r.getRoomType(), r.getPricePerDay(), s); });
            }
        });

        Button deleteBtn = new Button("🗑 Delete Room"); deleteBtn.getStyleClass().add("btn-danger");
        deleteBtn.setDisable(!isAdmin);
        deleteBtn.setOnAction(e -> {
            Room r = table.getSelectionModel().getSelectedItem();
            if (r != null && showConfirmation("Confirm Deletion", "Permanently remove Room " + r.getRoomNumber() + "?")) {
                hs.deleteRoom(r);
                showAlert(Alert.AlertType.INFORMATION, "Deleted", "Room inventory item removed.");
            }
        });

        Button exportBtn = new Button("⬇ Export CSV");
        exportBtn.setOnAction(e -> exportCSV("Rooms.csv", hs.getRooms()));

        ToggleButton availableToggle = new ToggleButton("Show Available Today");
        availableToggle.selectedProperty().addListener((obs, oldV, newV) -> {
            filteredRooms.setPredicate(room -> newV ? "Available".equals(room.getStatus()) : true);
        });

        HBox bar = new HBox(15, new Label("  Actions: "), editBtn, deleteBtn, exportBtn, availableToggle);
        bar.setAlignment(Pos.CENTER_LEFT);

        VBox layout = new VBox(15, new Label("Manage Rooms"), form, new Separator(), bar, table, createRefreshBox());
        layout.setPadding(new Insets(20));
        VBox.setVgrow(table, Priority.ALWAYS);
        tab.setContent(layout);
        return tab;
    }

    // ── ADMINISTRATIVE CENTER ──────────────────────────────────────────────
    public Tab buildAdminCenterTab() {
        Tab tab = new Tab("🔐 Admin Center");
        tab.setClosable(false);
        if (!isAdmin) {
            tab.setContent(new Label("Unauthorized Access. Admin only."));
            return tab;
        }

        VBox layout = new VBox(30);
        layout.setPadding(new Insets(30));

        // Row 1: Analytics Pie Chart
        Label chartTitle = new Label("Revenue Contribution by Room Type");
        chartTitle.getStyleClass().add("section-title");

        PieChart pieChart = new PieChart();
        pieChart.setLegendVisible(true);
        pieChart.setLabelsVisible(true);
        refreshPieChart(pieChart);

        // Auto-refresh chart when history changes
        hs.getHistory().addListener((javafx.collections.ListChangeListener<BookingHistory>) c -> refreshPieChart(pieChart));

        VBox chartSection = new VBox(10, chartTitle, pieChart);
        chartSection.getStyleClass().add("stat-card");
        chartSection.setPrefHeight(400);

        // Row 2: Staff Management
        Label staffTitle = new Label("Staff System Access");
        staffTitle.getStyleClass().add("section-title");

        TableView<Staff> staffTable = new TableView<>(hs.getAllStaff());
        staffTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        TableColumn<Staff, String> sUser = new TableColumn<>("Username"); sUser.setCellValueFactory(new PropertyValueFactory<>("username"));
        TableColumn<Staff, String> sRole = new TableColumn<>("Role"); sRole.setCellValueFactory(new PropertyValueFactory<>("role"));
        staffTable.getColumns().addAll(sUser, sRole);

        // Add Staff Form
        HBox staffForm = new HBox(10);
        TextField uField = new TextField(); uField.setPromptText("New Username");
        PasswordField pField = new PasswordField(); pField.setPromptText("Password");
        ComboBox<String> rCombo = new ComboBox<>(FXCollections.observableArrayList("Admin", "Receptionist"));
        rCombo.setValue("Receptionist");
        Button addStaffBtn = new Button("Add Staff"); addStaffBtn.getStyleClass().add("btn-primary");
        
        addStaffBtn.setOnAction(e -> {
            if (uField.getText().isEmpty() || pField.getText().isEmpty()) return;
            hs.addStaff(uField.getText(), pField.getText(), rCombo.getValue());
            uField.clear(); pField.clear();
        });

        Button removeStaffBtn = new Button("🗑 Revoke Access"); removeStaffBtn.getStyleClass().add("btn-danger");
        removeStaffBtn.setOnAction(e -> {
            Staff s = staffTable.getSelectionModel().getSelectedItem();
            if (s != null && showConfirmation("Revoke Access", "Permanently delete account for " + s.getUsername() + "?")) {
                hs.removeStaff(s);
            }
        });

        staffForm.getChildren().addAll(uField, pField, rCombo, addStaffBtn);
        VBox staffSection = new VBox(15, staffTitle, staffForm, staffTable, removeStaffBtn);

        layout.getChildren().addAll(chartSection, new Separator(), staffSection, createRefreshBox());
        
        ScrollPane sp = new ScrollPane(layout);
        sp.setFitToWidth(true);
        tab.setContent(sp);
        return tab;
    }

    private void refreshPieChart(PieChart chart) {
        ObservableList<PieChart.Data> pieData = FXCollections.observableArrayList();
        java.util.Map<String, Double> revMap = hs.getRevenueByRoomType();
        revMap.forEach((type, rev) -> {
            pieData.add(new PieChart.Data(type + " ($" + rev.intValue() + ")", rev));
        });
        chart.setData(pieData);
    }

    // ── CUSTOMERS ──────────────────────────────────────────────────────────
    public Tab buildCustomersTab() {
        Tab tab = new Tab("👤 Customers");
        tab.setClosable(false);

        GridPane form = new GridPane();
        form.setHgap(10); form.setVgap(10); form.setPadding(new Insets(10));
        TextField nameField = new TextField(); nameField.setPromptText("Name");
        TextField contactField = new TextField(); contactField.setPromptText("Phone");
        TextArea notesField = new TextArea(); notesField.setPrefRowCount(2); notesField.setPromptText("VIP, Allergies...");
        
        Button addBtn = new Button("➕ Register Customer"); addBtn.getStyleClass().add("btn-primary");
        form.add(new Label("Name:"), 0, 0); form.add(nameField, 1, 0);
        form.add(new Label("Contact:"), 0, 1); form.add(contactField, 1, 1);
        form.add(new Label("Notes:"), 0, 2); form.add(notesField, 1, 2);
        form.add(addBtn, 1, 3);

        TableView<Customer> table = new TableView<>(hs.getCustomers());
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        TableColumn<Customer, String> cName = new TableColumn<>("Name"); cName.setCellValueFactory(new PropertyValueFactory<>("name"));
        TableColumn<Customer, String> cPhone = new TableColumn<>("Phone"); cPhone.setCellValueFactory(new PropertyValueFactory<>("contactNumber"));
        TableColumn<Customer, String> cNotes = new TableColumn<>("Notes"); cNotes.setCellValueFactory(new PropertyValueFactory<>("notes"));
        table.getColumns().addAll(cName, cPhone, cNotes);

        TextField searchF = new TextField(); searchF.setPromptText("Search name...");
        searchF.textProperty().addListener((obs, oldV, newV) -> {
            table.setItems(hs.getCustomers().filtered(c -> c.getName().toLowerCase().contains(newV.toLowerCase())));
        });

        addBtn.setOnAction(e -> {
            hs.addCustomer(nameField.getText(), contactField.getText(), notesField.getText());
            nameField.clear(); contactField.clear(); notesField.clear();
            showAlert(Alert.AlertType.INFORMATION, "Success", "Customer registered.");
        });

        HBox filterBox = new HBox(10, new Label("Search: "), searchF);
        filterBox.setAlignment(Pos.CENTER_LEFT);

        VBox layout = new VBox(15, new Label("Manage Customers"), form, new Separator(), filterBox, table, createRefreshBox());
        layout.setPadding(new Insets(20));
        VBox.setVgrow(table, Priority.ALWAYS);
        tab.setContent(layout);
        return tab;
    }

    // ── BOOKINGS & HISTORY ─────────────────────────────────────────────────
    public Tab buildBookingTab() {
        Tab tab = new Tab("📋 Bookings");
        tab.setClosable(false);

        TabPane innerTabs = new TabPane();
        innerTabs.getStyleClass().add("main-tabs");

        // Active Bookings Tab
        Tab activeTab = new Tab("Active Stays"); activeTab.setClosable(false);
        GridPane form = new GridPane();
        form.setHgap(10); form.setVgap(10); form.setPadding(new Insets(10));
        
        ComboBox<String> custBox = new ComboBox<>();
        ComboBox<Integer> roomBox = new ComboBox<>();
        
        // Dynamic Sync for ComboBoxes
        Runnable refreshCombos = () -> {
            custBox.setItems(FXCollections.observableArrayList(hs.getCustomers().stream().map(Customer::getName).collect(Collectors.toList())));
            roomBox.setItems(FXCollections.observableArrayList(hs.getRooms().stream().filter(r->"Available".equals(r.getStatus())).map(Room::getRoomNumber).collect(Collectors.toList())));
        };
        refreshCombos.run();

        tab.setOnSelectionChanged(e -> {
            if(tab.isSelected()) refreshCombos.run();
        });
        
        // Listeners for data changes
        hs.getCustomers().addListener((javafx.collections.ListChangeListener<Customer>) c -> refreshCombos.run());
        hs.getRooms().addListener((javafx.collections.ListChangeListener<Room>) c -> refreshCombos.run());

        DatePicker dIn = new DatePicker(); DatePicker dOut = new DatePicker();
        Button bookBtn = new Button("✅ Book Room"); bookBtn.getStyleClass().add("btn-primary");
        
        form.add(new Label("Guest:"), 0,0); form.add(custBox, 1,0);
        form.add(new Label("Room:"), 0,1); form.add(roomBox, 1,1);
        form.add(new Label("Check-In:"), 0,2); form.add(dIn, 1,2);
        form.add(new Label("Check-Out:"), 0,3); form.add(dOut, 1,3);
        form.add(bookBtn, 1,4);

        bookBtn.setOnAction(e -> {
            String res = hs.bookRoom(custBox.getValue(), roomBox.getValue(), dIn.getValue(), dOut.getValue());
            if ("SUCCESS".equals(res)) showAlert(Alert.AlertType.INFORMATION, "Booked", "Reservation complete.");
            else showAlert(Alert.AlertType.ERROR, "Failed", res);
        });

        TableView<Booking> table = new TableView<>(hs.getBookings());
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        TableColumn<Booking, String> bName = new TableColumn<>("Guest"); bName.setCellValueFactory(new PropertyValueFactory<>("customerName"));
        TableColumn<Booking, Integer> bRoom = new TableColumn<>("Room"); bRoom.setCellValueFactory(new PropertyValueFactory<>("roomNumber"));
        TableColumn<Booking, String> bIn = new TableColumn<>("In"); bIn.setCellValueFactory(new PropertyValueFactory<>("checkInDate"));
        TableColumn<Booking, String> bOut = new TableColumn<>("Out"); bOut.setCellValueFactory(new PropertyValueFactory<>("checkOutDate"));
        
        // Red highlight for checkout today/past
        bOut.setCellFactory(col -> new TableCell<Booking, String>() {
            @Override protected void updateItem(String item, boolean emp) {
                super.updateItem(item, emp);
                if (emp || item == null) { setText(null); setStyle(""); return; }
                setText(item);
                LocalDate t = LocalDate.parse(item);
                if (!t.isAfter(LocalDate.now())) setStyle("-fx-text-fill: #D8000C; -fx-font-weight: bold; -fx-background-color: #FFBABA;");
                else setStyle("");
            }
        });
        table.getColumns().addAll(bName, bRoom, bIn, bOut);

        Button outBtn = new Button("🚪 Checkout & Invoice"); outBtn.getStyleClass().add("btn-danger");
        outBtn.setOnAction(e -> {
            Booking b = table.getSelectionModel().getSelectedItem();
            if (b != null && showConfirmation("Confirm Checkout", "Proceed with checkout for " + b.getCustomerName() + "?")) {
                String summary = hs.checkoutBooking(b);
                showAlert(Alert.AlertType.INFORMATION, "Hotel Invoice", summary);
            }
        });

        VBox activeLayout = new VBox(15, form, new Separator(), new Label("Active Stays:"), table, outBtn);
        activeLayout.setPadding(new Insets(15));
        activeTab.setContent(new VBox(activeLayout, createRefreshBox()));

        // History Tab
        Tab histTab = new Tab("Archive History"); histTab.setClosable(false);
        TableView<BookingHistory> hTable = new TableView<>(hs.getHistory());
        hTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        TableColumn<BookingHistory, String> hName = new TableColumn<>("Guest"); hName.setCellValueFactory(new PropertyValueFactory<>("customerName"));
        TableColumn<BookingHistory, Integer> hRoom = new TableColumn<>("Room"); hRoom.setCellValueFactory(new PropertyValueFactory<>("roomNumber"));
        TableColumn<BookingHistory, String> hOut = new TableColumn<>("Checked Out"); hOut.setCellValueFactory(new PropertyValueFactory<>("checkOutDate"));
        TableColumn<BookingHistory, Double> hBill = new TableColumn<>("Bill ($)"); hBill.setCellValueFactory(new PropertyValueFactory<>("billAmount"));
        hTable.getColumns().addAll(hName, hRoom, hOut, hBill);

        Button expHistBtn = new Button("⬇ Export Archive CSV");
        expHistBtn.setOnAction(e -> exportCSV("BookingHistory.csv", hs.getHistory()));

        VBox histLayout = new VBox(15, new Label("Past Stays Log:"), hTable, expHistBtn);
        histLayout.setPadding(new Insets(15));
        histTab.setContent(new VBox(histLayout, createRefreshBox()));

        innerTabs.getTabs().addAll(activeTab, histTab);
        VBox layout = new VBox(innerTabs);
        VBox.setVgrow(innerTabs, Priority.ALWAYS);
        tab.setContent(layout);
        return tab;
    }

    private void exportCSV(String fname, ObservableList<?> items) {
        try {
            String home = System.getProperty("user.home");
            Path desktopPath = Paths.get(home, "Desktop");
            if (!Files.exists(desktopPath)) {
                // Fallback to user home if Desktop isn't standard (common on some Windows setups)
                desktopPath = Paths.get(home);
            }
            String path = desktopPath.resolve(fname).toString();
            
            FileWriter fw = new FileWriter(path);
            for (Object obj : items) {
                String line = "";
                if (obj instanceof Room) {
                    Room r = (Room) obj;
                    line = String.format("%d,%s,%.2f,%s", r.getRoomNumber(), r.getRoomType(), r.getPricePerDay(), r.getStatus());
                } else if (obj instanceof Booking) {
                    Booking b = (Booking) obj;
                    line = String.format("%s,%d,%s,%s", b.getCustomerName(), b.getRoomNumber(), b.getCheckInDate(), b.getCheckOutDate());
                } else if (obj instanceof BookingHistory) {
                    BookingHistory h = (BookingHistory) obj;
                    line = String.format("%s,%d,%s,%.2f", h.getCustomerName(), h.getRoomNumber(), h.getCheckOutDate(), h.getBillAmount());
                } else if (obj instanceof Customer) {
                    Customer c = (Customer) obj;
                    line = String.format("%s,%s,%s", c.getName(), c.getContactNumber(), c.getNotes().replace(",", ";"));
                } else if (obj instanceof Staff) {
                    Staff s = (Staff) obj;
                    line = String.format("%s,%s", s.getUsername(), s.getRole());
                } else {
                    line = obj.toString();
                }
                fw.write(line + "\n");
            }
            fw.close();
            showAlert(Alert.AlertType.INFORMATION, "Export", "Saved to: " + path);
        } catch (Exception e) {
            System.err.println("[ERROR] CSV Export failed: " + e.getMessage());
            showAlert(Alert.AlertType.ERROR, "Export Failed", "Could not save CSV: " + e.getMessage());
        }
    }


    private void showAlert(Alert.AlertType type, String t, String m) {
        Alert a = new Alert(type); a.setTitle(t); a.setHeaderText(null); a.setContentText(m); a.showAndWait();
    }

    private boolean showConfirmation(String title, String m) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION);
        a.setTitle(title); a.setHeaderText(null); a.setContentText(m);
        Optional<ButtonType> res = a.showAndWait();
        return res.isPresent() && res.get() == ButtonType.OK;
    }
}
