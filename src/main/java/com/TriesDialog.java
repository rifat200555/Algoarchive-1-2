package com.example;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import java.util.Optional;

public class TriesDialog {

    public static int ask(String problemTitle) {
        Dialog<Integer> dialog = new Dialog<>();
        dialog.setTitle("Problem Solved!");
        dialog.setHeaderText(null);

        VBox content = new VBox(16);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(20, 30, 10, 30));
        content.setStyle("-fx-background-color: #0f172a;");

        Text congrats = new Text("Congratulations! \uD83C\uDF89");
        congrats.setStyle("-fx-fill: #22c55e; -fx-font-size: 18; -fx-font-weight: 900;");

        Text title = new Text("\"" + problemTitle + "\"");
        title.setStyle("-fx-fill: #f1f5f9; -fx-font-size: 13; -fx-font-weight: 700;");
        title.setWrappingWidth(320);

        Text question = new Text("How many tries did it take?");
        question.setStyle("-fx-fill: #94a3b8; -fx-font-size: 13;");

        HBox tryButtons = new HBox(10);
        tryButtons.setAlignment(Pos.CENTER);
        ToggleGroup group = new ToggleGroup();
        final int[] selected = {1};

        String[] labels = {"1", "2", "3", "4", "5+"};
        for (int i = 0; i < labels.length; i++) {
            final int tries = (i < 4) ? (i + 1) : 5;
            ToggleButton btn = new ToggleButton(labels[i]);
            btn.setToggleGroup(group);
            btn.setPrefWidth(52);
            btn.setPrefHeight(44);
            btn.setStyle(unselected());
            if (i == 0) { btn.setSelected(true); btn.setStyle(selected()); }
            btn.selectedProperty().addListener((obs, o, n) -> {
                if (n) { selected[0] = tries; btn.setStyle(selected()); }
                else btn.setStyle(unselected());
            });
            tryButtons.getChildren().add(btn);
        }

        Text hint = new Text("Accuracy = Total Solved / Total Attempts × 100");
        hint.setStyle("-fx-fill: #475569; -fx-font-size: 11; -fx-font-style: italic;");

        content.getChildren().addAll(congrats, title, question, tryButtons, hint);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().setStyle("-fx-background-color: #0f172a; -fx-border-color: #06b6d4; -fx-border-width: 1.5;");

        ButtonType saveBtn = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        Button save = (Button) dialog.getDialogPane().lookupButton(saveBtn);
        save.setStyle("-fx-background-color: #06b6d4; -fx-text-fill: #0a0a0a; -fx-font-weight: 900; -fx-font-size: 13; -fx-background-radius: 8; -fx-padding: 8 24;");
        Button cancel = (Button) dialog.getDialogPane().lookupButton(ButtonType.CANCEL);
        cancel.setStyle("-fx-background-color: #1e293b; -fx-text-fill: #94a3b8; -fx-background-radius: 8; -fx-padding: 8 24;");

        dialog.setResultConverter(b -> b == saveBtn ? selected[0] : -1);
        Optional<Integer> result = dialog.showAndWait();
        return result.orElse(-1);
    }

    private static String unselected() {
        return "-fx-background-color: #1e293b; -fx-text-fill: #94a3b8; -fx-font-weight: 800; -fx-font-size: 14; -fx-background-radius: 10; -fx-border-color: #334155; -fx-border-radius: 10; -fx-cursor: hand;";
    }
    private static String selected() {
        return "-fx-background-color: #06b6d4; -fx-text-fill: #0a0a0a; -fx-font-weight: 900; -fx-font-size: 14; -fx-background-radius: 10; -fx-border-color: #0891b2; -fx-border-radius: 10; -fx-cursor: hand;";
    }
}