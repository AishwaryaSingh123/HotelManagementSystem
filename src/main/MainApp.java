package main;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TabPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.stage.Stage;
import view.LoginView;
import view.UIBuilder;
import service.HotelService;
import model.Staff;

public class MainApp extends Application {

    @Override
    public void start(Stage primaryStage) {
        
        // Show Login View First
        LoginView.show(primaryStage, () -> {
            // Once authenticated, launch the main UI
            launchMainUI(primaryStage);
        });

    }

    private void launchMainUI(Stage primaryStage) {
        Staff currentUser = HotelService.getInstance().getCurrentUser();

        // Header Bar 
        Label hotelName = new Label("THE OBEROI");
        hotelName.getStyleClass().add("app-title");

        Label tagline = new Label("Logged in as: " + currentUser.getUsername() + " (" + currentUser.getRole() + ")");
        tagline.getStyleClass().add("app-tagline");

        Button logoutBtn = new Button("LOGOUT");
        logoutBtn.getStyleClass().add("btn-danger");
        logoutBtn.setStyle("-fx-font-size: 11px; -fx-padding: 4 10;");
        logoutBtn.setOnAction(e -> {
            HotelService.getInstance().setCurrentUser(null); // Clear session
            start(primaryStage); // Restart login flow
        });

        HBox topInfo = new HBox(15, tagline, logoutBtn);
        topInfo.setAlignment(Pos.CENTER_LEFT);

        VBox header = new VBox(5, hotelName, topInfo);
        header.setPadding(new Insets(14, 20, 14, 20));
        header.getStyleClass().add("app-header");

        // Tabs 
        UIBuilder uiBuilder = new UIBuilder();

        TabPane tabPane = new TabPane();
        tabPane.getTabs().addAll(
                uiBuilder.buildDashboardTab(),
                uiBuilder.buildRoomsTab(),
                uiBuilder.buildCustomersTab(),
                uiBuilder.buildBookingTab()
        );
        if (currentUser.getRole().equals("Admin")) {
            tabPane.getTabs().add(uiBuilder.buildAdminCenterTab());
        }
        tabPane.getStyleClass().add("main-tabs");

        // Root Layout 
        VBox root = new VBox(header, tabPane);
        VBox.setVgrow(tabPane, javafx.scene.layout.Priority.ALWAYS);

        Scene scene = new Scene(root, 1080, 720);

        try {
            scene.getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());
        } catch (Exception e) {}

        primaryStage.setTitle("The Oberoi - Hotel Management");
        primaryStage.setScene(scene);
        primaryStage.setMinWidth(900);
        primaryStage.setMinHeight(600);
        // Force re-center
        primaryStage.centerOnScreen();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
