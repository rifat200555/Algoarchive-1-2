package com.example;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.layout.FlowPane;
import javafx.stage.Stage;
import javafx.event.ActionEvent;

import java.io.IOException;
import java.util.List;

public class TopicSelectionController {

    @FXML private FlowPane algoContainer;
    @FXML private FlowPane dsContainer;

    private final List<String> algorithms = List.of(
            "Mathematical","Dynamic Programming","Sorting","Bit Magic","Greedy",
            "Binary Search","Recursion","Two-Pointer","Searching","DFS","BFS",
            "Sliding Window","Backtracking","Prefix Sum","Divide and Conquer",
            "Merge Sort","Union-Find","Kadane","LCS"
    );
    private final List<String> dataStructures = List.of(
            "Arrays","Strings","Hash","Tree","Graph","Matrix","Linked List","Stack",
            "Binary Search Tree","Heap","Queue","Map","Trie","Segment-Tree",
            "Set","Pointers","AVL-Tree"
    );

    @FXML
    public void initialize() {
        for (String topic : algorithms)    algoContainer.getChildren().add(createButton(topic, true));
        for (String topic : dataStructures) dsContainer.getChildren().add(createButton(topic, false));
    }

    private Button createButton(String topic, boolean isAlgorithm) {
        Button btn = new Button(topic);
        btn.setStyle("-fx-background-color: linear-gradient(to right, #0891b2, #06b6d4);" +
                "-fx-text-fill: #0a0a0a;-fx-font-weight: 700;-fx-background-radius: 12;" +
                "-fx-padding: 10 20;-fx-cursor: hand;");
        btn.setOnAction(e -> openTopic(topic, isAlgorithm));
        return btn;
    }

    private void openTopic(String topic, boolean isAlgorithm) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("TopicResult.fxml"));
            Parent root = loader.load();
            TopicResultController controller = loader.getController();
            if (isAlgorithm) controller.loadAlgorithm(topic);
            else             controller.loadDataStructure(topic);
            Stage stage = (Stage) algoContainer.getScene().getWindow();
            stage.setScene(new Scene(root, stage.getWidth(), stage.getHeight()));
            stage.show();
        } catch (IOException e) { e.printStackTrace(); }
    }

    @FXML
    private void handleBack(ActionEvent event) {
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        SceneUtil.switchTo(stage, "dashboard.fxml");
    }
}