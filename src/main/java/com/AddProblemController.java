package com.example;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.FlowPane;
import javafx.stage.Stage;

import java.io.IOException;

public class AddProblemController {

    @FXML private TextField titleField, linkField;
    @FXML private FlowPane  platformPane, difficultyPane, dsPane, algoPane;

    private final ToggleGroup platformGroup   = new ToggleGroup();
    private final ToggleGroup difficultyGroup = new ToggleGroup();
    private final ToggleGroup dsGroup         = new ToggleGroup();
    private final ToggleGroup algoGroup       = new ToggleGroup();

    @FXML
    public void initialize() {
        setupChips(platformPane, platformGroup,
                "Codeforces","LeetCode","AtCoder","GeeksForGeeks","CodeChef","HackerRank");
        setupChips(difficultyPane, difficultyGroup, "Easy","Medium","Hard");
        setupChips(dsPane, dsGroup,
                "Arrays","Strings","Hash","Tree","Graph","Matrix",
                "Linked List","Stack","Binary Search Tree","Heap","Queue",
                "Map","Trie","Segment-Tree","Set","Pointers","AVL-Tree");
        setupChips(algoPane, algoGroup,
                "Mathematical","Dynamic Programming","Sorting","Bit Magic",
                "Greedy","Binary Search","Recursion","Two-Pointer",
                "Searching","DFS","BFS","Sliding Window","Backtracking",
                "Prefix Sum","Divide and Conquer","Merge Sort",
                "Union-Find","Kadane","LCS");
    }

    private void setupChips(FlowPane pane, ToggleGroup group, String... options) {
        for (String option : options) {
            ToggleButton btn = new ToggleButton(option);
            btn.setToggleGroup(group);
            btn.setStyle(unselected());
            btn.selectedProperty().addListener((obs, o, n) ->
                    btn.setStyle(n ? selected() : unselected()));
            pane.getChildren().add(btn);
        }
    }

    @FXML
    private void handleSave(ActionEvent event) {
        String title = titleField.getText().trim();
        String link  = linkField.getText().trim();

        if (title.isEmpty()) { showAlert("Missing Title", "Please enter a problem title."); return; }

        String platform   = togText(platformGroup,   "Other");
        String difficulty = togText(difficultyGroup, "Easy");
        String ds         = togText(dsGroup,         "None");
        String algo       = togText(algoGroup,       "None");
        String username   = SessionManager.getCurrentUsername();

        // ── Run network call in background thread ─────────────────────────
        Thread t = new Thread(() -> {
            try {
                SocketClient.addProblem(title, platform, link, difficulty, ds, algo, username);
                Platform.runLater(() -> {
                    showAlert("Saved!", "\"" + title + "\" has been archived successfully.");
                    try { switchToDashboard(event); } catch (Exception ex) { ex.printStackTrace(); }
                });
            } catch (Exception e) {
                Platform.runLater(() ->
                        showAlert("Error", "Could not save problem: " + e.getMessage()));
            }
        });
        t.setDaemon(true);
        t.start();
    }

    @FXML
    private void handleCancel(ActionEvent event) throws IOException {
        switchToDashboard(event);
    }

    private void switchToDashboard(ActionEvent event) throws IOException {
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        Scene scene = new Scene(FXMLLoader.load(getClass().getResource("dashboard.fxml")));
        stage.setScene(scene);
        stage.setMaximized(false);
        stage.setMaximized(true);
        stage.show();
    }

    private String togText(ToggleGroup g, String def) {
        return g.getSelectedToggle() != null
                ? ((ToggleButton) g.getSelectedToggle()).getText() : def;
    }

    private void showAlert(String title, String message) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        a.setTitle(title); a.setHeaderText(null); a.showAndWait();
    }

    private String unselected() {
        return "-fx-background-color:#0f0f1a;-fx-text-fill:#94a3b8;" +
                "-fx-border-color:#334155;-fx-border-width:1.2;" +
                "-fx-border-radius:22;-fx-background-radius:22;" +
                "-fx-padding:8 16;-fx-font-size:12.5;-fx-font-weight:600;-fx-cursor:hand;";
    }
    private String selected() {
        return "-fx-background-color:#06b6d4;-fx-text-fill:#0a0a0a;" +
                "-fx-font-weight:800;-fx-border-color:rgba(255,255,255,0.12);" +
                "-fx-border-width:1.2;-fx-border-radius:22;-fx-background-radius:22;" +
                "-fx-padding:8 16;-fx-font-size:12.5;-fx-cursor:hand;";
    }
}