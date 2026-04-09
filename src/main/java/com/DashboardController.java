package com.example;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.stage.Stage;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

public class DashboardController {

    @FXML private Text        txtUserName;
    @FXML private Text        txtUserInitials;
    @FXML private Text        txtTotalProblems;
    @FXML private Text        txtSolvedProblems;
    @FXML private Text        txtRevisionDue;
    @FXML private Text        txtNotesSaved;
    @FXML private Text        txtAccuracy;
    @FXML private Text        txtAccuracyLabel;
    @FXML private ProgressBar progressEasy;
    @FXML private ProgressBar progressMedium;
    @FXML private ProgressBar progressHard;
    @FXML private ProgressBar progressAccuracy;
    @FXML private Text        txtEasyCount;
    @FXML private Text        txtMediumCount;
    @FXML private Text        txtHardCount;
    @FXML private VBox        recentActivityBox;
    @FXML private Text        txtSuggest1;
    @FXML private Text        txtSuggest2;
    @FXML private Text        txtSuggest3;
    @FXML private Text        txtSuggest1Count;
    @FXML private Text        txtSuggest2Count;
    @FXML private Text        txtSuggest3Count;
    @FXML private Button      btnNewInput;
    @FXML private Button      btnProgress;
    @FXML private Button      btnRevision;
    @FXML private Button      btnNotes;
    @FXML private Button      btnShortlist;

    private int userId;

    // ── Cancellation flag — set true when navigating away ────────────────
    private final AtomicBoolean stopped = new AtomicBoolean(false);

    private static final int REFRESH_INTERVAL_MS = 5000; // refresh every 5 seconds

    private final List<String> algorithms = List.of(
            "Mathematical","Dynamic Programming","Sorting","Bit Magic",
            "Greedy","Binary Search","Recursion","Two-Pointer",
            "Searching","DFS","BFS","Sliding Window","Backtracking",
            "Prefix Sum","Divide and Conquer","Merge Sort","Union-Find",
            "Kadane","LCS"
    );

    @FXML
    public void initialize() {
        userId = SessionManager.getCurrentUserId();
        String username = SessionManager.getCurrentUsername();

        if (txtUserName     != null) txtUserName.setText(username);
        if (txtUserInitials != null) txtUserInitials.setText(
                username.isEmpty() ? "?" : String.valueOf(username.charAt(0)).toUpperCase());

        if (!SessionManager.isLoggedIn()) {
            String gs = "-fx-opacity:0.35;-fx-cursor:default;";
            if (btnNewInput  != null) { btnNewInput.setDisable(true);  btnNewInput.setStyle(gs); }
            if (btnProgress  != null) { btnProgress.setDisable(true);  btnProgress.setStyle(gs); }
            if (btnRevision  != null) { btnRevision.setDisable(true);  btnRevision.setStyle(gs); }
            if (btnNotes     != null) { btnNotes.setDisable(true);     btnNotes.setStyle(gs);    }
            if (btnShortlist != null) { btnShortlist.setDisable(true); btnShortlist.setStyle(gs);}
        }

        // ── Start polling loop in background ─────────────────────────────
        Thread poller = new Thread(() -> {
            while (!stopped.get()) {
                fetchAndUpdate();
                // Wait REFRESH_INTERVAL_MS, but wake up immediately if stopped
                for (int i = 0; i < REFRESH_INTERVAL_MS / 200; i++) {
                    if (stopped.get()) return;
                    try { Thread.sleep(200); } catch (InterruptedException e) { return; }
                }
            }
        });
        poller.setDaemon(true);
        poller.start();
    }

    // ── Fetches all data and pushes to UI ─────────────────────────────────
    private void fetchAndUpdate() {
        if (stopped.get()) return;
        try {
            // 1. Stats
            int[] stats  = SocketClient.getStats(userId);
            int total    = stats[0], solved   = stats[1], revDue  = stats[2];
            int notes    = stats[3], easy     = stats[4], medium  = stats[5];
            int hard     = stats[6], attempts = stats[7];
            double accuracy = attempts > 0 ? (solved * 100.0 / attempts) : 0.0;

            // 2. All problems with per-user solved flag
            List<String> allLines = SocketClient.sendCommand("GET_ALL|" + userId);
            if (stopped.get()) return;

            Map<String, Integer> topicTotal  = new LinkedHashMap<>();
            Map<String, Integer> topicSolved = new LinkedHashMap<>();
            for (String algo : algorithms) { topicTotal.put(algo,0); topicSolved.put(algo,0); }

            List<String[]> recentItems = new ArrayList<>();
            for (String line : allLines) {
                if (line.equals("PROBLEMS") || line.isBlank()) continue;
                String[] p = line.split("\\|", -1);
                if (p.length < 9) continue;
                String algo    = p[6];
                boolean marked = p[7].equals("1");
                if (topicTotal.containsKey(algo)) {
                    topicTotal.put(algo,  topicTotal.get(algo)  + 1);
                    if (marked) topicSolved.put(algo, topicSolved.get(algo) + 1);
                }
                if (marked && recentItems.size() < 5) recentItems.add(p);
            }

            // 3. Suggestions: ratio = solved/total, lowest first, alpha tie-break
            List<String> suggest = new ArrayList<>(algorithms);
            suggest.sort((a, b) -> {
                int tA = topicTotal.get(a), tB = topicTotal.get(b);
                int sA = topicSolved.get(a), sB = topicSolved.get(b);
                double rA = tA == 0 ? 0.0 : (double) sA / tA;
                double rB = tB == 0 ? 0.0 : (double) sB / tB;
                int cmp = Double.compare(rA, rB);
                return cmp != 0 ? cmp : a.compareTo(b);
            });

            String s1 = suggest.size() > 0 ? suggest.get(0) : "—";
            String s2 = suggest.size() > 1 ? suggest.get(1) : "—";
            String s3 = suggest.size() > 2 ? suggest.get(2) : "—";
            String c1 = formatRatio(topicSolved.get(s1), topicTotal.get(s1));
            String c2 = formatRatio(topicSolved.get(s2), topicTotal.get(s2));
            String c3 = formatRatio(topicSolved.get(s3), topicTotal.get(s3));

            final double fa = accuracy;
            final List<String[]> fr = recentItems;
            final String fs1=s1,fs2=s2,fs3=s3,fc1=c1,fc2=c2,fc3=c3;
            final int ftotal=total,fsolved=solved,frevDue=revDue,fnotes=notes;
            final int feasy=easy,fmedium=medium,fhard=hard,fattempts=attempts;

            if (stopped.get()) return;

            Platform.runLater(() -> {
                if (stopped.get()) return;

                // Stats
                if (txtTotalProblems  != null) txtTotalProblems.setText(String.valueOf(ftotal));
                if (txtSolvedProblems != null) txtSolvedProblems.setText(String.valueOf(fsolved));
                if (txtRevisionDue    != null) txtRevisionDue.setText(String.valueOf(frevDue));
                if (txtNotesSaved     != null) txtNotesSaved.setText(String.valueOf(fnotes));
                if (txtEasyCount      != null) txtEasyCount.setText(String.valueOf(feasy));
                if (txtMediumCount    != null) txtMediumCount.setText(String.valueOf(fmedium));
                if (txtHardCount      != null) txtHardCount.setText(String.valueOf(fhard));

                if (txtAccuracy != null) {
                    txtAccuracy.setText(fattempts == 0 ? "—" : String.format("%.1f%%", fa));
                    String color = fa >= 70 ? "#22c55e" : fa >= 40 ? "#f59e0b" : "#ef4444";
                    if (fattempts > 0)
                        txtAccuracy.setStyle("-fx-fill:"+color+";-fx-font-size:34;-fx-font-weight:900;");
                }
                if (txtAccuracyLabel != null)
                    txtAccuracyLabel.setText(fattempts == 0 ? "No attempts yet"
                            : fsolved + " solved / " + fattempts + " attempts");
                if (progressAccuracy != null)
                    progressAccuracy.setProgress(fattempts == 0 ? 0 : fa / 100.0);

                double maxD = Math.max(1, Math.max(feasy, Math.max(fmedium, fhard)));
                if (progressEasy   != null) progressEasy.setProgress(feasy   / maxD);
                if (progressMedium != null) progressMedium.setProgress(fmedium / maxD);
                if (progressHard   != null) progressHard.setProgress(fhard   / maxD);

                // Recent Activity
                if (recentActivityBox != null) {
                    recentActivityBox.getChildren().clear();
                    if (fr.isEmpty()) {
                        Text empty = new Text("No activity yet. Start solving!");
                        empty.setStyle("-fx-fill:#475569;-fx-font-size:13;-fx-font-style:italic;");
                        recentActivityBox.getChildren().add(empty);
                    } else {
                        for (String[] p : fr) {
                            String dc = switch (p[4].toLowerCase()) {
                                case "easy"   -> "#22c55e";
                                case "medium" -> "#f59e0b";
                                case "hard"   -> "#ef4444";
                                default       -> "#94a3b8";
                            };
                            VBox item = new VBox(2);
                            item.setStyle("-fx-padding:8 12;-fx-background-color:rgba(30,41,59,0.6);" +
                                    "-fx-background-radius:8;-fx-border-color:rgba(56,189,248,0.15);" +
                                    "-fx-border-radius:8;-fx-border-width:1;");
                            Text title = new Text("✓ " + p[1]);
                            title.setStyle("-fx-fill:#f1f5f9;-fx-font-size:13;-fx-font-weight:700;");
                            Text meta = new Text(p[6] + " • " + p[4]);
                            meta.setStyle("-fx-fill:"+dc+";-fx-font-size:11;-fx-font-weight:600;");
                            item.getChildren().addAll(title, meta);
                            recentActivityBox.getChildren().add(item);
                        }
                    }
                }

                // Suggested Topics
                if (txtSuggest1      != null) txtSuggest1.setText(fs1);
                if (txtSuggest2      != null) txtSuggest2.setText(fs2);
                if (txtSuggest3      != null) txtSuggest3.setText(fs3);
                if (txtSuggest1Count != null) txtSuggest1Count.setText(fc1);
                if (txtSuggest2Count != null) txtSuggest2Count.setText(fc2);
                if (txtSuggest3Count != null) txtSuggest3Count.setText(fc3);
            });

        } catch (Exception e) {
            // Network hiccup — silently skip, next poll will retry
            e.printStackTrace();
        }
    }

    private String formatRatio(Integer solved, Integer total) {
        if (solved == null || total == null) return "";
        if (total == 0) return "0 problems in archive";
        int pct = (int) Math.round(solved * 100.0 / total);
        return solved + " / " + total + " solved (" + pct + "%)";
    }

    // ── Stop the poller before switching scene ────────────────────────────
    private void leave(ActionEvent e, String fxml) {
        stopped.set(true);
        Stage stage = (Stage)((Node)e.getSource()).getScene().getWindow();
        SceneUtil.switchTo(stage, fxml);
    }

    @FXML private void handleNewInput(ActionEvent e) { if (guestBlocked()) return; leave(e,"add-problem.fxml"); }
    @FXML private void handleSearch(ActionEvent e)   { leave(e,"TopicSelection.fxml"); }
    @FXML private void handleProgress(ActionEvent e) { if (guestBlocked()) return; leave(e,"FullArchive.fxml"); }
    @FXML private void handleRevision(ActionEvent e) { if (guestBlocked()) return; leave(e,"Revision.fxml"); }
    @FXML private void handleNotes(ActionEvent e)    { if (guestBlocked()) return; leave(e,"Notes.fxml"); }
    @FXML private void handleShortlist(ActionEvent e){ if (guestBlocked()) return; leave(e,"search.fxml"); }
    @FXML private void handleLogout(ActionEvent e)   {
        stopped.set(true);
        SessionManager.setCurrentUser(-1,"Guest");
        Stage stage = (Stage)((Node)e.getSource()).getScene().getWindow();
        SceneUtil.switchTo(stage,"hello-view.fxml");
    }

    @FXML private void handleProgressClick(javafx.scene.input.MouseEvent event) throws Exception {
        if (!SessionManager.isLoggedIn()) { showGuestAlert(); return; }
        stopped.set(true);
        Stage stage = (Stage)((Node)event.getSource()).getScene().getWindow();
        SceneUtil.switchTo(stage,"FullArchive.fxml");
    }

    private boolean guestBlocked() { if (!SessionManager.isLoggedIn()) { showGuestAlert(); return true; } return false; }
    private void showGuestAlert() {
        new Alert(Alert.AlertType.WARNING,"Please log in to access this feature.",ButtonType.OK).showAndWait();
    }
}