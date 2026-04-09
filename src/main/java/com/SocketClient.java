package com.example;

import java.io.*;
import java.net.*;
import java.util.*;

/**
 * ALL server communication goes through here.
 * One-shot socket per command (opens → sends → reads → closes).
 * Controllers MUST NOT use SQLite directly — use these methods instead.
 */
public class SocketClient {

    private static String SERVER_IP   = "localhost";
    private static int    SERVER_PORT = 9090;
    private static final int TIMEOUT_MS = 5000; // 5 second timeout

    public static void setServer(String ip, int port) {
        SERVER_IP   = ip;
        SERVER_PORT = port;
    }

    public static String getServerIp() { return SERVER_IP; }

    // ── Core: send one command, read lines until END ───────────────────────
    public static List<String> sendCommand(String command) throws Exception {
        Socket socket = new Socket();
        socket.connect(new InetSocketAddress(SERVER_IP, SERVER_PORT), TIMEOUT_MS);
        socket.setSoTimeout(TIMEOUT_MS);

        try (socket;
             PrintWriter out = new PrintWriter(
                     new OutputStreamWriter(socket.getOutputStream()), true);
             BufferedReader in = new BufferedReader(
                     new InputStreamReader(socket.getInputStream()))) {

            out.println(command);

            List<String> lines = new ArrayList<>();
            String line;
            while ((line = in.readLine()) != null && !line.equals("END")) {
                lines.add(line);
            }
            return lines;
        }
    }

    // ── PING ──────────────────────────────────────────────────────────────
    public static boolean ping() {
        try {
            List<String> r = sendCommand("PING");
            return !r.isEmpty() && r.get(0).equals("PONG");
        } catch (Exception e) { return false; }
    }

    // ── LOGIN → [id, username] ────────────────────────────────────────────
    public static String[] login(String username, String password) throws Exception {
        List<String> r = sendCommand("LOGIN|" + username + "|" + password);
        if (r.isEmpty()) throw new Exception("No response from server");
        String[] p = r.get(0).split("\\|");
        if (p[0].equals("SUCCESS")) return new String[]{p[1], p[2]};
        throw new Exception(p.length > 1 ? p[1] : "Login failed");
    }

    // ── REGISTER ──────────────────────────────────────────────────────────
    public static String[] register(String username, String password) throws Exception {
        List<String> r = sendCommand("REGISTER|" + username + "|" + password);
        if (r.isEmpty()) throw new Exception("No response from server");
        String[] p = r.get(0).split("\\|");
        if (p[0].equals("SUCCESS")) return new String[]{p[1], p[2]};
        throw new Exception(p.length > 1 ? p[1] : "Registration failed");
    }

    // ── ADD PROBLEM ───────────────────────────────────────────────────────
    public static void addProblem(String title, String platform, String link,
                                  String difficulty, String ds, String algo,
                                  String username) throws Exception {
        List<String> r = sendCommand("ADD|" + title + "|" + platform + "|" + link +
                "|" + difficulty + "|" + ds + "|" + algo + "|" + username);
        if (r.isEmpty()) throw new Exception("No response from server");
        String[] p = r.get(0).split("\\|");
        if (!p[0].equals("SUCCESS"))
            throw new Exception(p.length > 1 ? p[1] : "Failed to add problem");
    }

    // ── GET PROBLEMS BY TOPIC ─────────────────────────────────────────────
    public static List<Problem> getProblems(String topic, String type) throws Exception {
        List<String> r = sendCommand("GET|" + topic + "|" + type);
        return parseProblems(r);
    }

    // ── GET ALL PROBLEMS ──────────────────────────────────────────────────
    public static List<Problem> getAllProblems(int userId) throws Exception {
        List<String> r = sendCommand("GET_ALL|" + userId);
        return parseProblems(r);
    }

    // ── SEARCH ────────────────────────────────────────────────────────────
    // Any field can be empty string to skip that filter
    public static List<Problem> search(String title, String platform,
                                       String difficulty, String ds,
                                       String algo) throws Exception {
        List<String> r = sendCommand("SEARCH|" +
                safe(title) + "|" + safe(platform) + "|" +
                safe(difficulty) + "|" + safe(ds) + "|" + safe(algo));
        return parseProblems(r);
    }

    // ── MARK PROGRESS ─────────────────────────────────────────────────────
    public static void markProgress(int userId, int problemId, boolean isMarked,
                                    int tries, String solvedDate) throws Exception {
        sendCommand("MARK|" + userId + "|" + problemId + "|" +
                (isMarked ? 1 : 0) + "|" + tries + "|" +
                (solvedDate != null ? solvedDate : ""));
    }

    // ── GET STATS ─────────────────────────────────────────────────────────
    // Returns int[8]: [total, solved, revDue, notes, easy, medium, hard, attempts]
    public static int[] getStats(int userId) throws Exception {
        List<String> r = sendCommand("GET_STATS|" + userId);
        if (r.isEmpty()) return new int[8];
        String[] p = r.get(0).split("\\|");
        if (!p[0].equals("STATS")) return new int[8];
        int[] stats = new int[8];
        for (int i = 0; i < 8 && i + 1 < p.length; i++)
            stats[i] = Integer.parseInt(p[i + 1]);
        return stats;
    }

    // ── GET NOTES ─────────────────────────────────────────────────────────
    public static List<String[]> getNotes(int userId) throws Exception {
        List<String> r = sendCommand("GET_NOTES|" + userId);
        List<String[]> notes = new ArrayList<>();
        for (String line : r) {
            if (line.equals("NOTES") || line.isBlank()) continue;
            String[] parts = line.split("\\|", -1);
            // Decode newlines in content field (index 2)
            if (parts.length > 2) parts[2] = parts[2].replace("\\n", "\n");
            notes.add(parts);
        }
        return notes;
    }

    // ── SAVE NOTE → new note id ───────────────────────────────────────────
    public static int saveNote(int noteId, int userId, String title,
                               String content, String topic) throws Exception {
        // Encode newlines so they survive the pipe-delimited protocol
        String encodedContent = content == null ? "" : content
                .replace("|", "")
                .replace("\r\n", "\\n")
                .replace("\n",   "\\n")
                .replace("\r",   "\\n");
        List<String> r = sendCommand("SAVE_NOTE|" + noteId + "|" + userId + "|" +
                safe(title) + "|" + encodedContent + "|" + safe(topic));
        if (r.isEmpty()) return -1;
        String[] p = r.get(0).split("\\|");
        return p[0].equals("SUCCESS") ? Integer.parseInt(p[1]) : -1;
    }

    // ── DELETE NOTE ───────────────────────────────────────────────────────
    public static void deleteNote(int noteId, int userId) throws Exception {
        sendCommand("DELETE_NOTE|" + noteId + "|" + userId);
    }

    // ── GET REVISION LIST ─────────────────────────────────────────────────
    public static List<String[]> getRevision(int userId) throws Exception {
        List<String> r = sendCommand("GET_REVISION|" + userId);
        List<String[]> list = new ArrayList<>();
        for (String line : r) {
            if (line.equals("REVISION") || line.isBlank()) continue;
            list.add(line.split("\\|", -1));
        }
        return list;
    }

    // ── MARK REVISED ─────────────────────────────────────────────────────
    public static void markRevised(int userId, int problemId) throws Exception {
        sendCommand("MARK_REVISED|" + userId + "|" + problemId);
    }

    // ── Internal helpers ──────────────────────────────────────────────────
    private static List<Problem> parseProblems(List<String> lines) {
        List<Problem> list = new ArrayList<>();
        for (String line : lines) {
            if (line.equals("PROBLEMS") || line.isBlank()) continue;
            String[] p = line.split("\\|", -1);
            if (p.length >= 7) {
                list.add(new Problem(p[1], p[2], p[3], p[4], p[5], p[6]));
            }
        }
        return list;
    }

    // Sanitize: strip pipes and newlines from user input before sending
    private static String safe(String s) {
        if (s == null) return "";
        return s.replace("|", "").replace("\n", " ").replace("\r", "");
    }
}