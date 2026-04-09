package com.example;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import java.io.IOException;

public class HelloController {

    @FXML private TextField     userIdField;
    @FXML private PasswordField passwordField;
    @FXML private Label         errorLabel;
    @FXML private TextField     regUsernameField;
    @FXML private PasswordField regPasswordField;
    @FXML private PasswordField regConfirmField;
    @FXML private Label         regErrorLabel;
    @FXML private VBox          loginBox;
    @FXML private VBox          registerBox;
    @FXML private Button        loginBtn;

    @FXML
    private void onLoginClick(ActionEvent event) {
        String username = userIdField.getText().trim();
        String password = passwordField.getText().trim();
        if (username.isEmpty() || password.isEmpty()) {
            showError(errorLabel, "Please enter username and password."); return;
        }
        if (loginBtn != null) loginBtn.setDisable(true);
        showError(errorLabel, "");

        // ── Background thread so UI doesn't freeze ────────────────────
        Thread t = new Thread(() -> {
            try {
                String[] result = SocketClient.login(username, password);
                // result[0] = id, result[1] = username
                Platform.runLater(() -> {
                    if (loginBtn != null) loginBtn.setDisable(false);
                    SessionManager.setCurrentUser(Integer.parseInt(result[0]), result[1]);
                    try { switchTo(event, "dashboard.fxml"); }
                    catch (Exception e) { e.printStackTrace(); }
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    if (loginBtn != null) loginBtn.setDisable(false);
                    showError(errorLabel, e.getMessage());
                });
            }
        });
        t.setDaemon(true);
        t.start();
    }

    @FXML
    protected void onGuestClick(ActionEvent event) throws IOException {
        SessionManager.setCurrentUser(-1, "Guest");
        switchTo(event, "GuestBrowse.fxml");
    }

    @FXML private void onShowRegister() {
        loginBox.setVisible(false); loginBox.setManaged(false);
        registerBox.setVisible(true); registerBox.setManaged(true);
    }

    @FXML private void onShowLogin() {
        registerBox.setVisible(false); registerBox.setManaged(false);
        loginBox.setVisible(true); loginBox.setManaged(true);
        showError(errorLabel, "");
    }

    @FXML
    private void onRegisterClick(ActionEvent event) {
        String username = regUsernameField.getText().trim();
        String password = regPasswordField.getText().trim();
        String confirm  = regConfirmField.getText().trim();

        if (username.isEmpty() || password.isEmpty() || confirm.isEmpty()) {
            showError(regErrorLabel, "All fields required."); return; }
        if (username.length() < 3) {
            showError(regErrorLabel, "Username min 3 chars."); return; }
        if (password.length() < 4) {
            showError(regErrorLabel, "Password min 4 chars."); return; }
        if (!password.equals(confirm)) {
            showError(regErrorLabel, "Passwords don't match."); return; }

        // ── Background thread ─────────────────────────────────────────
        Thread t = new Thread(() -> {
            try {
                String[] result = SocketClient.register(username, password);
                Platform.runLater(() -> {
                    new Alert(Alert.AlertType.INFORMATION,
                            "Account created! You can now log in.", ButtonType.OK).showAndWait();
                    onShowLogin();
                    userIdField.setText(username);
                });
            } catch (Exception e) {
                Platform.runLater(() -> showError(regErrorLabel, e.getMessage()));
            }
        });
        t.setDaemon(true);
        t.start();
    }

    private void showError(Label lbl, String msg) {
        if (lbl == null) return;
        lbl.setText(msg);
        lbl.setVisible(!msg.isEmpty());
        lbl.setManaged(!msg.isEmpty());
    }

    private void switchTo(ActionEvent event, String fxml) throws IOException {
        Parent root = FXMLLoader.load(getClass().getResource(fxml));
        Stage stage = (Stage)((Node)event.getSource()).getScene().getWindow();
        stage.setScene(new Scene(root));
        stage.setMaximized(false); stage.setMaximized(true); stage.show();
    }
}