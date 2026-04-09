package com.example;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.text.Text;

import java.awt.Desktop;
import java.net.URI;
import java.time.LocalDate;

public class MarkableCardController {

    @FXML private HBox   cardRoot;
    @FXML private Text   titleText;
    @FXML private Text   metaText;
    @FXML private Button markBtn;

    private int     problemId;
    private String  problemTitle;
    private String  problemLink;
    private boolean isMarked;

    // ── Called from FullArchiveController ────────────────────────────────
    public void setData(int id, String title, String meta,
                        String link, int markedStatus) {
        this.problemId    = id;
        this.problemTitle = title;
        this.problemLink  = link;
        this.isMarked     = (markedStatus == 1);
        titleText.setText(title);
        metaText.setText(meta);
        updateButtonStyle();
    }

    // ── Backward-compat overload (no link) ───────────────────────────────
    public void setData(int id, String title, String meta, int markedStatus) {
        setData(id, title, meta, null, markedStatus);
    }

    // ── Fires when user clicks anywhere on the card (declared in FXML) ───
    @FXML
    private void handleCardClick(MouseEvent event) {
        // If click landed on the Mark button, let the button handle it
        if (event.getTarget() instanceof Button) return;
        openLink();
    }

    // ── Fires when user clicks the Mark Done button ───────────────────────
    @FXML
    private void handleToggleMark() {
        int userId = SessionManager.getCurrentUserId();
        if (userId == -1) { isMarked = !isMarked; updateButtonStyle(); return; }

        boolean newMark = !isMarked;
        int tries = 1;

        if (newMark) {
            tries = TriesDialog.ask(problemTitle);
            if (tries == -1) return;
        }

        isMarked = newMark;
        String today = LocalDate.now().toString();
        final int finalTries = tries;

        Thread t = new Thread(() -> {
            try {
                SocketClient.markProgress(userId, problemId, isMarked, finalTries, today);
            } catch (Exception e) { e.printStackTrace(); }
        });
        t.setDaemon(true);
        t.start();

        updateButtonStyle();
    }

    private void openLink() {
        if (problemLink == null || problemLink.isBlank()) return;
        try {
            Desktop.getDesktop().browse(new URI(problemLink));
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void updateButtonStyle() {
        if (isMarked) {
            markBtn.setText("✓ COMPLETED");
            markBtn.setStyle(
                    "-fx-background-color:linear-gradient(to bottom right,#10b981,#059669);" +
                            "-fx-text-fill:white;-fx-font-weight:900;-fx-font-size:12;" +
                            "-fx-font-family:'Segoe UI';-fx-background-radius:25;" +
                            "-fx-effect:dropshadow(gaussian,rgba(16,185,129,0.4),12,0,0,3);" +
                            "-fx-cursor:hand;");
        } else {
            markBtn.setText("MARK DONE");
            markBtn.setStyle(
                    "-fx-background-color:linear-gradient(to bottom right,#6366f1,#a855f7);" +
                            "-fx-text-fill:white;-fx-font-weight:900;-fx-font-size:12;" +
                            "-fx-font-family:'Segoe UI';-fx-background-radius:25;" +
                            "-fx-effect:dropshadow(gaussian,rgba(168,85,247,0.4),12,0,0,3);" +
                            "-fx-cursor:hand;");
        }
    }
}