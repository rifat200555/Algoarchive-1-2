package com.example;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.stage.Stage;

import java.util.List;

public class NotesController {

    @FXML private VBox      notesList;
    @FXML private TextField searchField;
    @FXML private TextField noteTitleField;
    @FXML private TextField noteTopicField;
    @FXML private TextArea  noteContentArea;
    @FXML private Text      editorStatus;
    @FXML private Button    saveBtn;
    @FXML private Button    deleteBtn;

    private int currentNoteId = -1;
    private final int userId  = SessionManager.getCurrentUserId();

    @FXML
    public void initialize() {
        loadNotesList();
        if (searchField != null)
            searchField.textProperty().addListener((obs, o, n) -> loadNotesList());
        clearEditor();
    }

    private void loadNotesList() {
        Thread t = new Thread(() -> {
            try {
                List<String[]> notes = SocketClient.getNotes(userId);
                String filter = searchField != null ? searchField.getText().toLowerCase() : "";
                Platform.runLater(() -> {
                    notesList.getChildren().clear();
                    boolean any = false;
                    for (String[] n : notes) {
                        if (n.length < 5) continue;
                        String title   = n[1], content = n[2];
                        String topic   = n[3], updated = n[4];
                        if (!filter.isBlank() &&
                                !title.toLowerCase().contains(filter) &&
                                !topic.toLowerCase().contains(filter) &&
                                !content.toLowerCase().contains(filter)) continue;
                        any = true;
                        int id = Integer.parseInt(n[0]);
                        VBox item = new VBox(4);
                        item.setStyle("-fx-background-color:#0f172a;-fx-border-color:#1e293b;" +
                                "-fx-border-radius:10;-fx-background-radius:10;-fx-padding:12 16;-fx-cursor:hand;");
                        Text t2 = new Text(title);
                        t2.setStyle("-fx-fill:#e2e8f0;-fx-font-size:13;-fx-font-weight:700;");
                        Text sub = new Text((!topic.isBlank() ? "🏷 " + topic + "   " : "") +
                                "🕐 " + (updated.length() >= 10 ? updated.substring(0,10) : updated));
                        sub.setStyle("-fx-fill:#64748b;-fx-font-size:11;");
                        item.getChildren().addAll(t2, sub);
                        item.setOnMouseEntered(e -> item.setStyle("-fx-background-color:#1e293b;" +
                                "-fx-border-color:#06b6d4;-fx-border-radius:10;-fx-background-radius:10;" +
                                "-fx-padding:12 16;-fx-cursor:hand;"));
                        item.setOnMouseExited(e -> item.setStyle("-fx-background-color:#0f172a;" +
                                "-fx-border-color:#1e293b;-fx-border-radius:10;-fx-background-radius:10;" +
                                "-fx-padding:12 16;-fx-cursor:hand;"));
                        item.setOnMouseClicked(e -> loadNoteIntoEditor(id, title, content, topic));
                        notesList.getChildren().add(item);
                    }
                    if (!any) {
                        Text empty = new Text(filter.isBlank()
                                ? "No notes yet. Click '+ New' to start!" : "No results found.");
                        empty.setStyle("-fx-fill:#475569;-fx-font-style:italic;-fx-font-size:13;");
                        notesList.getChildren().add(empty);
                    }
                });
            } catch (Exception e) { e.printStackTrace(); }
        });
        t.setDaemon(true);
        t.start();
    }

    private void loadNoteIntoEditor(int id, String title, String content, String topic) {
        currentNoteId = id;
        if (noteTitleField  != null) noteTitleField.setText(title);
        if (noteTopicField  != null) noteTopicField.setText(topic != null ? topic : "");
        if (noteContentArea != null) noteContentArea.setText(content != null ? content : "");
        if (editorStatus    != null) editorStatus.setText("Editing note #" + id);
        if (deleteBtn       != null) deleteBtn.setDisable(false);
    }

    @FXML private void handleNewNote() { clearEditor(); if (noteTitleField != null) noteTitleField.requestFocus(); }

    @FXML
    private void handleSaveNote() {
        String title   = noteTitleField  != null ? noteTitleField.getText().trim()  : "";
        String topic   = noteTopicField  != null ? noteTopicField.getText().trim()  : "";
        String content = noteContentArea != null ? noteContentArea.getText()        : "";
        if (title.isBlank()) {
            if (editorStatus != null) editorStatus.setText("⚠ Title cannot be empty."); return;
        }
        final int noteId = currentNoteId;
        Thread t = new Thread(() -> {
            try {
                int newId = SocketClient.saveNote(noteId, userId, title, content, topic);
                Platform.runLater(() -> {
                    currentNoteId = newId;
                    if (editorStatus != null) editorStatus.setText("✅ Saved!");
                    if (deleteBtn    != null) deleteBtn.setDisable(false);
                    loadNotesList();
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    if (editorStatus != null) editorStatus.setText("❌ Save failed: " + e.getMessage());
                });
            }
        });
        t.setDaemon(true);
        t.start();
    }

    @FXML
    private void handleDeleteNote() {
        if (currentNoteId == -1) return;
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete this note permanently?", ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Delete Note");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                final int id = currentNoteId;
                Thread t = new Thread(() -> {
                    try {
                        SocketClient.deleteNote(id, userId);
                        Platform.runLater(() -> { clearEditor(); loadNotesList(); });
                    } catch (Exception e) { e.printStackTrace(); }
                });
                t.setDaemon(true);
                t.start();
            }
        });
    }

    private void clearEditor() {
        currentNoteId = -1;
        if (noteTitleField  != null) noteTitleField.clear();
        if (noteTopicField  != null) noteTopicField.clear();
        if (noteContentArea != null) noteContentArea.clear();
        if (editorStatus    != null) editorStatus.setText("New note — start typing!");
        if (deleteBtn       != null) deleteBtn.setDisable(true);
    }

    @FXML
    private void handleBack(ActionEvent event) {
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        SceneUtil.switchTo(stage, "dashboard.fxml");
    }
}