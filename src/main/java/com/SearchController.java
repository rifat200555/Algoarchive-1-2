package com.example;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class SearchController {

    @FXML private TextField searchField;
    @FXML private ComboBox<String> platformBox;
    @FXML private ComboBox<String> difficultyBox;
    @FXML private ComboBox<String> dsBox;
    @FXML private ComboBox<String> algoBox;

    @FXML
    public void initialize() {
        platformBox.getItems().addAll("All Platforms","Codeforces","LeetCode","AtCoder","GeeksForGeeks","CodeChef","HackerRank");
        difficultyBox.getItems().addAll("All Difficulties","Easy","Medium","Hard");
        dsBox.getItems().addAll("All DS","Arrays","Strings","Hash","Tree","Graph","Matrix","Linked List","Stack","Binary Search Tree","Heap","Queue","Map","Trie","Segment-Tree","Set","Pointers","AVL-Tree");
        algoBox.getItems().addAll("All Algorithms","Mathematical","Dynamic Programming","Sorting","Bit Magic","Greedy","Binary Search","Recursion","Two-Pointer","Searching","DFS","BFS","Sliding Window","Backtracking","Prefix Sum","Divide and Conquer","Merge Sort","Union-Find","Kadane","LCS");
        platformBox.getSelectionModel().selectFirst();
        difficultyBox.getSelectionModel().selectFirst();
        dsBox.getSelectionModel().selectFirst();
        algoBox.getSelectionModel().selectFirst();
    }

    @FXML
    private void handleSearch(ActionEvent event) throws Exception {
        String title      = searchField.getText().trim();
        String platform   = platformBox.getValue();
        String difficulty = difficultyBox.getValue();
        String ds         = dsBox.getValue();
        String algo       = algoBox.getValue();

        if (platform   != null && platform.startsWith("All"))   platform   = null;
        if (difficulty != null && difficulty.startsWith("All")) difficulty = null;
        if (ds         != null && ds.startsWith("All"))         ds         = null;
        if (algo       != null && algo.startsWith("All"))       algo       = null;

        FXMLLoader loader = new FXMLLoader(getClass().getResource("SearchResult.fxml"));
        Parent root = loader.load();
        SearchResultController ctrl = loader.getController();
        ctrl.loadResults(title, platform, difficulty, ds, algo);

        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        stage.setScene(new Scene(root, stage.getWidth(), stage.getHeight()));
        stage.show();
    }

    @FXML
    private void handleBack(ActionEvent event) {
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        SceneUtil.switchTo(stage, "dashboard.fxml");
    }
}