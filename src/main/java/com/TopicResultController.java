package com.example;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.event.ActionEvent;
import javafx.stage.Stage;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class TopicResultController {

    @FXML private VBox cardContainer;
    @FXML private Text topicTitle;

    private final AtomicBoolean stopped = new AtomicBoolean(false);
    private static final int REFRESH_MS = 5000;

    private String lastTopic;
    private String lastType;

    public void loadAlgorithm(String topic) {
        topicTitle.setText("Algorithm: " + topic);
        startPolling(topic, "ALGO");
    }

    public void loadDataStructure(String topic) {
        topicTitle.setText("Data Structure: " + topic);
        startPolling(topic, "DS");
    }

    private void startPolling(String topic, String type) {
        lastTopic = topic;
        lastType  = type;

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
            List<Problem> problems = SocketClient.getProblems(lastTopic, lastType);
            if (stopped.get()) return;

            Platform.runLater(() -> {
                if (stopped.get()) return;
                cardContainer.getChildren().clear();

                if (problems.isEmpty()) {
                    Text empty = new Text("No problems stored under this category yet.");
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
        SceneUtil.switchTo(stage, "TopicSelection.fxml");
    }
}