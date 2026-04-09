package com.example;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;
import javafx.scene.text.Text;
import java.awt.Desktop;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;

public class ProblemCardController {

    @FXML private HBox   root;
    @FXML private Text   titleText;
    @FXML private Text   metaText;
    @FXML private Button markBtn;

    private String  link;
    private int     problemId    = -1;
    private String  problemTitle;
    private boolean isMarked     = false;
    private int     userId;

    public void setData(Problem problem) {
        this.problemTitle = problem.getTitle();
        this.link         = problem.getLink();
        this.userId       = SessionManager.getCurrentUserId();

        titleText.setText(problem.getTitle());
        metaText.setText(problem.getDifficulty() + "  •  " + problem.getPlatform());

        // Load mark status from server in background
        Thread t = new Thread(() -> {
            try {
                // Use GET_ALL to check if this problem is marked by this user
                // More efficient: search by title in the full list
                // We search for the problem id first
                List<com.example.Problem> probs = SocketClient.getAllProblems(userId);
                // find this problem — match by title (server gives us id|title|...|is_marked|tries)
                // Actually we need raw lines for is_marked — use sendCommand directly
                java.util.List<String> lines = SocketClient.sendCommand("GET_ALL|" + userId);
                for (String line : lines) {
                    if (line.equals("PROBLEMS") || line.isBlank()) continue;
                    String[] p = line.split("\\|", -1);
                    if (p.length >= 9 && p[1].equals(problemTitle)) {
                        problemId = Integer.parseInt(p[0]);
                        isMarked  = p[7].equals("1");
                        break;
                    }
                }
                Platform.runLater(this::updateButtonStyle);
            } catch (Exception e) { e.printStackTrace(); }
        });
        t.setDaemon(true);
        t.start();

        updateButtonStyle();

        root.setOnMouseClicked(e -> {
            if (!(e.getTarget() instanceof Button)) openLink();
        });
    }

    @FXML
    private void handleToggleMark() {
        if (userId == -1) return;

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

    private void updateButtonStyle() {
        if (markBtn == null) return;
        if (isMarked) {
            markBtn.setText("✓ DONE");
            markBtn.setStyle("-fx-background-color:linear-gradient(to right,#10b981,#059669);" +
                    "-fx-text-fill:white;-fx-font-weight:900;-fx-font-size:11;" +
                    "-fx-background-radius:20;-fx-padding:6 14;-fx-cursor:hand;");
        } else {
            markBtn.setText("MARK DONE");
            markBtn.setStyle("-fx-background-color:linear-gradient(to right,#6366f1,#a855f7);" +
                    "-fx-text-fill:white;-fx-font-weight:900;-fx-font-size:11;" +
                    "-fx-background-radius:20;-fx-padding:6 14;-fx-cursor:hand;");
        }
    }

    private void openLink() {
        if (link == null || link.isBlank()) return;
        try { Desktop.getDesktop().browse(new URI(link)); }
        catch (Exception e) { e.printStackTrace(); }
    }
}