package com.example;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import javafx.event.ActionEvent;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class FullArchiveController {

    @FXML private VBox mainContainer;

    private final AtomicBoolean stopped = new AtomicBoolean(false);
    private static final int REFRESH_MS = 5000;

    private final List<String> algorithms = List.of(
            "Mathematical","Dynamic Programming","Sorting","Bit Magic",
            "Greedy","Binary Search","Recursion","Two-Pointer",
            "Searching","DFS","BFS","Sliding Window","Backtracking",
            "Prefix Sum","Divide and Conquer","Merge Sort","Union-Find",
            "Kadane","LCS"
    );

    @FXML
    public void initialize() {
        // Show loading indicator on first load only
        Text loading = new Text("⏳ Loading problems...");
        loading.setStyle("-fx-fill:#06b6d4;-fx-font-size:14;-fx-font-weight:700;");
        mainContainer.getChildren().add(loading);

        Thread poller = new Thread(() -> {
            boolean firstRun = true;
            while (!stopped.get()) {
                fetchAndUpdate(firstRun, loading);
                firstRun = false;
                for (int i = 0; i < REFRESH_MS / 200; i++) {
                    if (stopped.get()) return;
                    try { Thread.sleep(200); } catch (InterruptedException e) { return; }
                }
            }
        });
        poller.setDaemon(true);
        poller.start();
    }

    private void fetchAndUpdate(boolean firstRun, Text loading) {
        if (stopped.get()) return;
        int userId = SessionManager.getCurrentUserId();
        try {
            List<String> lines = SocketClient.sendCommand("GET_ALL|" + userId);
            if (stopped.get()) return;

            // Build all section VBoxes on background thread
            List<VBox> sections = new java.util.ArrayList<>();
            for (String algo : algorithms) {
                if (stopped.get()) return;
                sections.add(buildSection(algo, lines));
            }

            if (stopped.get()) return;

            Platform.runLater(() -> {
                if (stopped.get()) return;
                mainContainer.getChildren().clear();
                for (VBox section : sections) {
                    mainContainer.getChildren().add(section);
                }
            });

        } catch (Exception e) {
            e.printStackTrace();
            if (!stopped.get()) {
                Platform.runLater(() -> {
                    if (stopped.get()) return;
                    mainContainer.getChildren().clear();
                    Text err = new Text("❌ Could not load: " + e.getMessage());
                    err.setStyle("-fx-fill:#ef4444;-fx-font-size:14;");
                    mainContainer.getChildren().add(err);
                });
            }
        }
    }

    private VBox buildSection(String algoName, List<String> allLines) {
        VBox sectionBox = new VBox(18);
        Text header = new Text("⚡ " + algoName.toUpperCase());
        header.setStyle("-fx-fill:#06b6d4;-fx-font-size:20;-fx-font-weight:900;" +
                "-fx-font-family:'Segoe UI';");
        sectionBox.getChildren().add(header);

        boolean hasData = false;
        for (String line : allLines) {
            if (stopped.get()) break;
            if (line.equals("PROBLEMS") || line.isBlank()) continue;
            String[] p = line.split("\\|", -1);
            if (p.length < 9) continue;
            if (!p[6].equals(algoName)) continue;

            hasData = true;
            int    id       = Integer.parseInt(p[0]);
            String title    = p[1];
            String platform = p[2];
            String link     = p[3];
            String diff     = p[4];
            int    isMarked = Integer.parseInt(p[7]);

            try {
                FXMLLoader loader = new FXMLLoader(
                        getClass().getResource("MarkableProblemCard.fxml"));
                Node card = loader.load();
                MarkableCardController ctrl = loader.getController();
                ctrl.setData(id, title, platform + " • " + diff, link, isMarked);
                sectionBox.getChildren().add(card);
            } catch (Exception e) { e.printStackTrace(); }
        }

        if (!hasData) {
            Text empty = new Text("   No problems tracked in this vault.");
            empty.setStyle("-fx-fill:#475569;-fx-font-style:italic;-fx-font-size:13;");
            sectionBox.getChildren().add(empty);
        }
        return sectionBox;
    }

    @FXML
    private void handleBack(ActionEvent event) {
        stopped.set(true);
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        SceneUtil.switchTo(stage, "dashboard.fxml");
    }
}