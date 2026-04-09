package com.example;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import java.io.IOException;

public class ServerSetupController {

    @FXML private TextField serverIpField;
    @FXML private Text      statusText;
    @FXML private Button    connectBtn;
    @FXML private Button    localBtn;

    @FXML
    public void initialize() {
        serverIpField.setText("192.168.1.");
    }

    @FXML
    private void handleConnect(ActionEvent event) {
        String ip = serverIpField.getText().trim();
        if (ip.isEmpty()) { setStatus("Please enter server IP.", "#ef4444"); return; }

        setStatus("Connecting to " + ip + ":9090 ...", "#f59e0b");
        connectBtn.setDisable(true);

        // Background thread — UI won't freeze
        Thread t = new Thread(() -> {
            SocketClient.setServer(ip, 9090);
            boolean ok = SocketClient.ping();
            Platform.runLater(() -> {
                connectBtn.setDisable(false);
                if (ok) {
                    setStatus("✅ Connected to " + ip + "!", "#22c55e");
                    try { goToLogin(event); }
                    catch (Exception e) { e.printStackTrace(); }
                } else {
                    setStatus("❌ Cannot connect. Is AlgoServer running?", "#ef4444");
                }
            });
        });
        t.setDaemon(true);
        t.start();
    }

    @FXML
    private void handleLocal(ActionEvent event) throws IOException {
        SocketClient.setServer("localhost", 9090);
        setStatus("Using localhost:9090 ...", "#06b6d4");
        goToLogin(event);
    }

    private void goToLogin(ActionEvent event) throws IOException {
        Parent root = FXMLLoader.load(getClass().getResource("hello-view.fxml"));
        Stage stage = (Stage)((Node)event.getSource()).getScene().getWindow();
        stage.setScene(new Scene(root));
        stage.setMaximized(false);
        stage.setMaximized(true);
        stage.show();
    }

    private void setStatus(String msg, String color) {
        if (statusText != null) {
            statusText.setText(msg);
            statusText.setStyle("-fx-fill: " + color + "; -fx-font-size: 13; -fx-font-weight: 700;");
        }
    }
}