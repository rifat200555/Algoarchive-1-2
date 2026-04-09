package com.example;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.stage.Stage;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class SearchResultController {

    @FXML private VBox cardContainer;
    @FXML private Text resultCountText;

    private final AtomicBoolean stopped = new AtomicBoolean(false);
    private static final int REFRESH_MS = 5000;

    // Search params — saved so the poller can re-run the same search
    private String lastTitle, lastPlatform, lastDifficulty, lastDs, lastAlgo;

    public void loadResults(String title, String platform,
                            String difficulty, String ds, String algo) {
        lastTitle      = title      != null ? title      : "";
        lastPlatform   = platform   != null ? platform   : "";
        lastDifficulty = difficulty != null ? difficulty : "";
        lastDs         = ds         != null ? ds         : "";
        lastAlgo       = algo       != null ? algo       : "";

        if (resultCountText != null) resultCountText.setText("Searching...");

        // Initial fetch immediately, then poll every 5s
        Thread poller = new Thread(() -> {
            while (!stopped.get()) {
                fetchAndUpdate();
                for (int i = 0; i < REFRESH_MS / 200; i++) {
                    if (stopped.get()) return;
                    try { Thread.sleep(200); } catch (InterruptedException e) { return; }
                }
            }
        });
        poller.setDaemon(true);
        poller.start();
    }

    private void fetchAndUpdate() {
        if (stopped.get()) return;
        try {
            List<Problem> problems = SocketClient.search(
                    lastTitle, lastPlatform, lastDifficulty, lastDs, lastAlgo);
            if (stopped.get()) return;

            Platform.runLater(() -> {
                if (stopped.get()) return;
                cardContainer.getChildren().clear();
                if (resultCountText != null)
                    resultCountText.setText(problems.size() + " result(s) found");

                if (problems.isEmpty()) {
                    Text empty = new Text("No problems matched your search.");
                    empty.setStyle("-fx-fill:#94a3b8;-fx-font-size:14;-fx-font-style:italic;");
                    cardContainer.getChildren().add(empty);
                    return;
                }
                for (Problem p : problems) {
                    try {
                        FXMLLoader loader = new FXMLLoader(
                                getClass().getResource("ProblemCard.fxml"));
                        Parent card = loader.load();
                        ProblemCardController ctrl = loader.getController();
                        ctrl.setData(p);
                        cardContainer.getChildren().add(card);
                    } catch (Exception e) { e.printStackTrace(); }
                }
            });
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleBack(ActionEvent event) {
        stopped.set(true);
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        SceneUtil.switchTo(stage, "search.fxml");
    }
}