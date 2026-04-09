package com.example;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.stage.Stage;

import java.awt.Desktop;
import java.net.URI;
import java.util.List;

public class RevisionController {

    @FXML private VBox cardContainer;
    private final int userId = SessionManager.getCurrentUserId();

    @FXML
    public void initialize() {
        loadRevisionProblems();
    }

    private void loadRevisionProblems() {
        cardContainer.getChildren().clear();

        Thread t = new Thread(() -> {
            try {
                List<String[]> list = SocketClient.getRevision(userId);
                Platform.runLater(() -> {
                    if (list.isEmpty()) {
                        Text empty = new Text("🎉  No problems due for revision yet! Keep solving.");
                        empty.setStyle("-fx-fill:#22c55e;-fx-font-size:15;-fx-font-weight:700;");
                        cardContainer.getChildren().add(empty);
                        return;
                    }
                    for (String[] r : list) {
                        if (r.length < 7) continue;
                        cardContainer.getChildren().add(buildCard(
                                Integer.parseInt(r[0]), r[1], r[2], r[3], r[4], r[5],
                                Integer.parseInt(r[6])));
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
                Platform.runLater(() -> {
                    Text err = new Text("❌ Could not load revision list: " + e.getMessage());
                    err.setStyle("-fx-fill:#ef4444;-fx-font-size:14;");
                    cardContainer.getChildren().add(err);
                });
            }
        });
        t.setDaemon(true);
        t.start();
    }

    private HBox buildCard(int id, String title, String platform,
                           String diff, String algo, String link, int daysAgo) {
        HBox card = new HBox(16);
        card.setStyle("-fx-background-color:rgba(30,41,59,0.8);-fx-background-radius:14;" +
                "-fx-padding:16 22;-fx-border-color:rgba(245,158,11,0.35);" +
                "-fx-border-width:1.5;-fx-border-radius:14;");

        VBox info = new VBox(5);
        HBox.setHgrow(info, Priority.ALWAYS);

        Text t = new Text(title);
        t.setStyle("-fx-fill:#38bdf8;-fx-font-size:15;-fx-font-weight:900;-fx-cursor:hand;");
        t.setOnMouseEntered(e -> t.setStyle("-fx-fill:#06b6d4;-fx-font-size:15;-fx-font-weight:900;-fx-underline:true;-fx-cursor:hand;"));
        t.setOnMouseExited(e  -> t.setStyle("-fx-fill:#38bdf8;-fx-font-size:15;-fx-font-weight:900;-fx-cursor:hand;"));
        t.setOnMouseClicked(e -> openLink(link));

        String dc = switch (diff == null ? "" : diff.toLowerCase()) {
            case "easy"   -> "#22c55e"; case "medium" -> "#f59e0b";
            case "hard"   -> "#ef4444"; default       -> "#94a3b8";
        };
        Text meta = new Text(platform + "  •  " + diff + "  •  " + algo);
        meta.setStyle("-fx-fill:" + dc + ";-fx-font-size:12;-fx-font-weight:700;");
        Text days = new Text("⏰ " + daysAgo + " days since solved   🔗 Click title to open problem");
        days.setStyle("-fx-fill:#f59e0b;-fx-font-size:12;-fx-font-weight:700;");

        info.getChildren().addAll(t, meta, days);

        Button doneBtn = new Button("✓  Mark as Revised");
        doneBtn.setStyle("-fx-background-color:linear-gradient(to right,#10b981,#059669);" +
                "-fx-text-fill:white;-fx-font-weight:900;-fx-font-size:12;" +
                "-fx-background-radius:20;-fx-padding:10 20;-fx-cursor:hand;");
        doneBtn.setOnAction(e -> {
            Thread th = new Thread(() -> {
                try {
                    SocketClient.markRevised(userId, id);
                    Platform.runLater(() -> {
                        cardContainer.getChildren().remove(card);
                        if (cardContainer.getChildren().isEmpty()) {
                            Text empty = new Text("🎉  All revised! Great work.");
                            empty.setStyle("-fx-fill:#22c55e;-fx-font-size:15;-fx-font-weight:700;");
                            cardContainer.getChildren().add(empty);
                        }
                    });
                } catch (Exception ex) { ex.printStackTrace(); }
            });
            th.setDaemon(true);
            th.start();
        });

        card.getChildren().addAll(info, doneBtn);
        return card;
    }

    private void openLink(String link) {
        if (link == null || link.isBlank()) return;
        try { Desktop.getDesktop().browse(new URI(link)); }
        catch (Exception e) { e.printStackTrace(); }
    }

    @FXML
    private void handleBack(ActionEvent event) {
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        SceneUtil.switchTo(stage, "dashboard.fxml");
    }
}