package view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import model.Staff;
import service.HotelService;
import service.SupabaseService;

public class LoginView {

    public static void show(Stage primaryStage, Runnable onSuccess) {
        VBox root = new VBox(20);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(50));
        root.setStyle("-fx-background-color: #222222;"); // Dark background

        VBox loginBox = new VBox(15);
        loginBox.getStyleClass().add("login-box");
        loginBox.setMaxWidth(400);
        loginBox.setAlignment(Pos.CENTER);

        Label title = new Label("THE OBEROI\nSecure Staff Login");
        title.getStyleClass().add("app-title");
        title.setAlignment(Pos.CENTER);
        title.setStyle("-fx-text-alignment: center; -fx-text-fill: #D4AF37;");

        TextField userField = new TextField();
        userField.setPromptText("Username");
        
        PasswordField passField = new PasswordField();
        passField.setPromptText("Password");

        Button loginBtn = new Button("AUTHORIZE");
        loginBtn.getStyleClass().add("btn-primary");
        loginBtn.setPrefWidth(200);

        Label errorLabel = new Label();
        errorLabel.setStyle("-fx-text-fill: red;");

        loginBtn.setOnAction(e -> {
            String u = userField.getText();
            String p = passField.getText();

            loginBtn.setDisable(true);
            errorLabel.setStyle("-fx-text-fill: white;");
            errorLabel.setText("Authenticating...");

            java.util.concurrent.CompletableFuture.supplyAsync(() -> SupabaseService.authenticate(u, p))
                .thenAccept(st -> {
                    javafx.application.Platform.runLater(() -> {
                        if (st != null) {
                            HotelService.getInstance().setCurrentUser(st);
                            onSuccess.run();
                        } else {
                            errorLabel.setStyle("-fx-text-fill: red;");
                            errorLabel.setText("Invalid credentials or no network.");
                            loginBtn.setDisable(false);
                        }
                    });
                });
        });

        loginBox.getChildren().addAll(title, userField, passField, loginBtn, errorLabel);
        root.getChildren().add(loginBox);

        Scene scene = new Scene(root, 980, 680);
        try {
            scene.getStylesheets().add(LoginView.class.getResource("/css/styles.css").toExternalForm());
        } catch (Exception ignored) {}
        
        primaryStage.setTitle("The Oberoi - Login");
        primaryStage.setScene(scene);
        primaryStage.show();
    }
}
