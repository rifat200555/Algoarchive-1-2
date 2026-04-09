package com.example;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.stage.Stage;

import java.awt.Desktop;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public class GuestBrowseController {

    @FXML private VBox  problemContainer;
    @FXML private Text  totalCountText;

    private final AtomicBoolean stopped     = new AtomicBoolean(false);
    // Track last known total so we only redraw when something actually changed
    private final AtomicInteger lastTotal   = new AtomicInteger(-1);
    private static final int    REFRESH_MS  = 3000; // check every 3 seconds

    private final List<String> algorithms = List.of(
            "Mathematical","Dynamic Programming","Sorting","Bit Magic",
            "Greedy","Binary Search","Recursion","Two-Pointer",
            "Searching","DFS","BFS","Sliding Window","Backtracking",
            "Prefix Sum","Divide and Conquer","Merge Sort","Union-Find",
            "Kadane","LCS"
    );

    @FXML
    public void initialize() {
        Thread poller = new Thread(() -> {
            while (!stopped.get()) {
                fetchAndUpdate();
                for (int i = 0; i < REFRESH_MS / 200; i++) {
                    if (stopped.get()) return;
                    try { Thread.sleep(200); }
                    catch (InterruptedException e) { return; }
                }
            }
        });
        poller.setDaemon(true);
        poller.start();
    }

    private void fetchAndUpdate() {
        if (stopped.get()) return;
        try {
            List<String> lines = SocketClient.sendCommand("GET_ALL|-1");
            if (stopped.get()) return;

            List<String[]> parsed = new ArrayList<>();
            for (String line : lines) {
                if (line.equals("PROBLEMS") || line.isBlank()) continue;
                String[] p = line.split("\\|", -1);
                if (p.length >= 7) parsed.add(p);
            }

            int total = parsed.size();

            // ── Only redraw if something actually changed ─────────────────
            if (total == lastTotal.get()) return;
            lastTotal.set(total);

            if (stopped.get()) return;

            // Build all UI nodes on background thread before touching scene
            List<VBox> sections = new ArrayList<>();
            for (String algo : algorithms) {
                if (stopped.get()) return;
                VBox section = new VBox(10);
                section.setStyle("-fx-padding:0 0 10 0;");
                boolean headerAdded = false;

                for (String[] p : parsed) {
                    if (!p[6].equals(algo)) continue;
                    if (!headerAdded) {
                        Text header = new Text("⚡ " + algo.toUpperCase());
                        header.setStyle("-fx-fill:#06b6d4;-fx-font-size:18;" +
                                "-fx-font-weight:900;");
                        section.getChildren().add(header);
                        headerAdded = true;
                    }
                    section.getChildren().add(buildCard(p[1], p[2], p[4], p[3]));
                }
                if (headerAdded) sections.add(section);
            }

            final int finalTotal = total;
            Platform.runLater(() -> {
                if (stopped.get()) return;
                problemContainer.getChildren().clear();
                if (totalCountText != null)
                    totalCountText.setText(finalTotal + " problems in the archive");
                for (VBox section : sections)
                    problemContainer.getChildren().add(section);
            });

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private HBox buildCard(String title, String platform,
                           String difficulty, String link) {
        HBox card = new HBox(16);
        card.setStyle("-fx-background-color:rgba(30,41,59,0.7);" +
                "-fx-background-radius:12;-fx-padding:14 20;" +
                "-fx-border-color:rgba(56,189,248,0.18);" +
                "-fx-border-width:1.2;-fx-border-radius:12;-fx-cursor:hand;");

        String dotColor = switch (difficulty == null ? "" : difficulty.toLowerCase()) {
            case "easy"   -> "#22c55e";
            case "medium" -> "#f59e0b";
            case "hard"   -> "#ef4444";
            default       -> "#94a3b8";
        };
        Text dot = new Text("●");
        dot.setStyle("-fx-fill:" + dotColor + ";-fx-font-size:14;");

        VBox info = new VBox(4);
        HBox.setHgrow(info, javafx.scene.layout.Priority.ALWAYS);
        Text titleText = new Text(title != null ? title : "");
        titleText.setStyle("-fx-fill:#f8fafc;-fx-font-size:15;-fx-font-weight:900;");
        Text metaText  = new Text((platform != null ? platform : "") +
                "  •  " + (difficulty != null ? difficulty : ""));
        metaText.setStyle("-fx-fill:" + dotColor +
                ";-fx-font-size:12;-fx-font-weight:700;");
        info.getChildren().addAll(titleText, metaText);

        Text linkLabel = new Text(link != null && !link.isBlank() ? "🔗 Open" : "");
        linkLabel.setStyle("-fx-fill:#38bdf8;-fx-font-size:12;" +
                "-fx-font-weight:700;-fx-cursor:hand;");
        card.getChildren().addAll(dot, info, linkLabel);

        if (link != null && !link.isBlank()) {
            card.setOnMouseClicked(e -> {
                try { Desktop.getDesktop().browse(new URI(link)); }
                catch (Exception ex) { ex.printStackTrace(); }
            });
            card.setOnMouseEntered(e -> card.setStyle(
                    "-fx-background-color:rgba(6,182,212,0.12);" +
                            "-fx-background-radius:12;-fx-padding:14 20;" +
                            "-fx-border-color:rgba(6,182,212,0.45);" +
                            "-fx-border-width:1.2;-fx-border-radius:12;-fx-cursor:hand;"));
            card.setOnMouseExited(e -> card.setStyle(
                    "-fx-background-color:rgba(30,41,59,0.7);" +
                            "-fx-background-radius:12;-fx-padding:14 20;" +
                            "-fx-border-color:rgba(56,189,248,0.18);" +
                            "-fx-border-width:1.2;-fx-border-radius:12;-fx-cursor:hand;"));
        }
        return card;
    }

    @FXML
    private void handleLogin(ActionEvent event) {
        stopped.set(true);
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        SceneUtil.switchTo(stage, "hello-view.fxml");
    }
}