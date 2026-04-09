package com.example;

import java.io.*;
import java.net.*;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicInteger;

public class AlgoServer {

    private static final int    PORT   = 9090;
    static final         String DB_URL =
            // WAL mode + 10-second busy timeout → multiple clients won't lock each other
            "jdbc:sqlite:algoarchive.db?journal_mode=WAL&busy_timeout=10000";

    // Track how many clients are currently connected
    private static final AtomicInteger connectedClients = new AtomicInteger(0);

    public static void main(String[] args) throws Exception {
        initDB();

        // SO_REUSEADDR: lets server restart instantly without "Address already in use"
        ServerSocket serverSocket = new ServerSocket();
        serverSocket.setReuseAddress(true);
        serverSocket.bind(new InetSocketAddress(PORT));

        String ip = InetAddress.getLocalHost().getHostAddress();

        System.out.println("════════════════════════════════════════════════");
        log("SERVER", "ALGOARCHIVE SERVER STARTED");
        log("SERVER", "IP   : " + ip);
        log("SERVER", "PORT : " + PORT);
        log("SERVER", "DB   : algoarchive.db  [WAL mode ON]");
        log("SERVER", "Waiting for clients...");
        System.out.println("════════════════════════════════════════════════");

        while (true) {
            Socket clientSocket = serverSocket.accept();
            Thread t = new Thread(new ClientHandler(clientSocket));
            t.setDaemon(true);
            t.start();
        }
    }

    // ── Database Setup ────────────────────────────────────────────────────
    static void initDB() throws SQLException {
        try (Connection c = DriverManager.getConnection(DB_URL);
             Statement s = c.createStatement()) {

            // Enable WAL at the connection level too (belt-and-suspenders)
            s.execute("PRAGMA journal_mode=WAL");
            s.execute("PRAGMA busy_timeout=10000");

            s.execute("""
                CREATE TABLE IF NOT EXISTS users (
                    id       INTEGER PRIMARY KEY AUTOINCREMENT,
                    username TEXT UNIQUE NOT NULL,
                    password TEXT NOT NULL
                )""");

            s.execute("""
                CREATE TABLE IF NOT EXISTS problems (
                    id         INTEGER PRIMARY KEY AUTOINCREMENT,
                    title      TEXT NOT NULL,
                    platform   TEXT,
                    link       TEXT,
                    difficulty TEXT,
                    topic_ds   TEXT,
                    topic_algo TEXT,
                    added_by   TEXT,
                    status     TEXT DEFAULT 'Not Done'
                )""");

            s.execute("""
                CREATE TABLE IF NOT EXISTS user_progress (
                    id         INTEGER PRIMARY KEY AUTOINCREMENT,
                    user_id    INTEGER NOT NULL,
                    problem_id INTEGER NOT NULL,
                    is_marked  INTEGER DEFAULT 0,
                    solved_date TEXT,
                    tries      INTEGER DEFAULT 1,
                    UNIQUE(user_id, problem_id)
                )""");

            s.execute("""
                CREATE TABLE IF NOT EXISTS notes (
                    id         INTEGER PRIMARY KEY AUTOINCREMENT,
                    user_id    INTEGER NOT NULL,
                    title      TEXT NOT NULL,
                    content    TEXT,
                    topic      TEXT,
                    created_at TEXT DEFAULT (datetime('now')),
                    updated_at TEXT DEFAULT (datetime('now'))
                )""");

            s.execute("INSERT OR IGNORE INTO users(username,password) VALUES('admin','admin123')");
            log("DB", "Database ready.");
        }
    }

    static void log(String type, String message) {
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        System.out.printf("[%s] [%-12s] %s%n", time, type, message);
    }

    // ════════════════════════════════════════════════════════════════════════
    // CLIENT HANDLER
    // ════════════════════════════════════════════════════════════════════════
    static class ClientHandler implements Runnable {

        private final Socket socket;
        private final String clientIP;
        private String currentUser = null; // set after LOGIN

        ClientHandler(Socket socket) {
            this.socket   = socket;
            this.clientIP = socket.getInetAddress().getHostAddress();
        }

        @Override
        public void run() {
            int total = connectedClients.incrementAndGet();
          //  log("CONNECT", clientIP + "  [active connections: " + total + "]");

            try (BufferedReader in  = new BufferedReader(
                    new InputStreamReader(socket.getInputStream()));
                 PrintWriter    out = new PrintWriter(
                         new OutputStreamWriter(socket.getOutputStream()), true)) {

                String command;
                while ((command = in.readLine()) != null) {
                    String response = handleCommand(command);
                    // Send each line of the response separately, then END marker
                    for (String line : response.split("\n", -1)) {
                        out.println(line);
                    }
                    out.println("END");
                }

            } catch (SocketException ignored) {
                // Normal: client closed socket after one-shot command
            } catch (Exception e) {
                log("ERROR", clientIP + " → " + e.getMessage());
            } finally {
                int remaining = connectedClients.decrementAndGet();

                // ── FIX 1: always log disconnect, not only for named sessions ──
                String who = (currentUser != null) ? currentUser : clientIP;
              //  log("DISCONNECT", who + "  [active connections: " + remaining + "]");

                try { socket.close(); } catch (Exception ignored) {}
            }
        }

        // ── Command Router ─────────────────────────────────────────────────
        private String handleCommand(String command) {
            if (command == null || command.isBlank()) return "ERROR|Empty command";

            String[] p    = command.split("\\|", -1);
            String   type = p[0].toUpperCase();

            try {
                return switch (type) {

                    case "PING" -> {
                        log("PING", clientIP);
                        yield "PONG";
                    }

                    case "LOGIN" -> {
                        if (p.length < 3) yield "ERROR|Missing fields";
                        yield handleLogin(p[1], p[2]);
                    }

                    case "REGISTER" -> {
                        if (p.length < 3) yield "ERROR|Missing fields";
                        yield handleRegister(p[1], p[2]);
                    }

                    case "ADD" -> {
                        if (p.length < 8) yield "ERROR|Missing fields";
                        yield handleAdd(p[1], p[2], p[3], p[4], p[5], p[6], p[7]);
                    }

                    case "GET" -> {
                        if (p.length < 3) yield "ERROR|Missing fields";
                        yield handleGet(p[1], p[2]);
                    }

                    case "GET_ALL" -> {
                        if (p.length < 2) yield "ERROR|Missing userId";
                        yield handleGetAll(p[1]);
                    }

                    case "MARK" -> {
                        if (p.length < 6) yield "ERROR|Missing fields";
                        yield handleMark(p[1], p[2], p[3], p[4], p[5]);
                    }

                    case "GET_STATS" -> {
                        if (p.length < 2) yield "ERROR|Missing userId";
                        yield handleGetStats(p[1]);
                    }

                    case "GET_NOTES" -> {
                        if (p.length < 2) yield "ERROR|Missing userId";
                        yield handleGetNotes(p[1]);
                    }

                    case "SAVE_NOTE" -> {
                        if (p.length < 6) yield "ERROR|Missing fields";
                        yield handleSaveNote(p[1], p[2], p[3], p[4], p[5]);
                    }

                    case "DELETE_NOTE" -> {
                        if (p.length < 3) yield "ERROR|Missing fields";
                        yield handleDeleteNote(p[1], p[2]);
                    }

                    case "GET_REVISION" -> {
                        if (p.length < 2) yield "ERROR|Missing userId";
                        yield handleGetRevision(p[1]);
                    }

                    case "MARK_REVISED" -> {
                        if (p.length < 3) yield "ERROR|Missing fields";
                        yield handleMarkRevised(p[1], p[2]);
                    }

                    case "SEARCH" -> {
                        // SEARCH|title|platform|difficulty|ds|algo
                        if (p.length < 6) yield "ERROR|Missing fields";
                        yield handleSearch(p[1], p[2], p[3], p[4], p[5]);
                    }

                    default -> "ERROR|Unknown command: " + type;
                };
            } catch (Exception e) {
                log("ERROR", "Command [" + type + "] failed: " + e.getMessage());
                return "ERROR|" + e.getMessage();
            }
        }

        // ── LOGIN ──────────────────────────────────────────────────────────
        private String handleLogin(String username, String password) throws SQLException {
            log("LOGIN", "Attempt: " + username + " from " + clientIP);
            try (Connection c = conn();
                 PreparedStatement ps = c.prepareStatement(
                         "SELECT id,username FROM users WHERE username=? AND password=?")) {
                ps.setString(1, username);
                ps.setString(2, password);
                ResultSet rs = ps.executeQuery();
                if (rs.next()) {
                    currentUser = rs.getString("username");
                    log("LOGIN", "✅ SUCCESS → " + currentUser + " (id=" + rs.getInt("id") + ")");
                    return "SUCCESS|" + rs.getInt("id") + "|" + rs.getString("username");
                }
                log("LOGIN", "❌ FAILED → " + username);
                return "ERROR|Invalid username or password";
            }
        }

        // ── REGISTER ───────────────────────────────────────────────────────
        private String handleRegister(String username, String password) throws SQLException {
            log("REGISTER", "New user: " + username);
            try (Connection c = conn();
                 PreparedStatement ps = c.prepareStatement(
                         "INSERT INTO users(username,password) VALUES(?,?)")) {
                ps.setString(1, username);
                ps.setString(2, password);
                ps.executeUpdate();
                ResultSet rs = c.prepareStatement("SELECT last_insert_rowid()").executeQuery();
                int newId = rs.next() ? rs.getInt(1) : -1;
                log("REGISTER", "✅ Created user id=" + newId + " username=" + username);
                return "SUCCESS|" + newId + "|" + username;
            } catch (SQLException e) {
                if (e.getMessage().contains("UNIQUE")) return "ERROR|Username already taken";
                throw e;
            }
        }

        // ── ADD PROBLEM ────────────────────────────────────────────────────
        private String handleAdd(String title, String platform, String link,
                                 String difficulty, String ds, String algo,
                                 String username) throws SQLException {
            log("ADD", "User: " + username + " → Title: " + title +
                    " | Platform: " + platform + " | Difficulty: " + difficulty);
            try (Connection c = conn();
                 PreparedStatement ps = c.prepareStatement(
                         "INSERT INTO problems(title,platform,link,difficulty,topic_ds,topic_algo,added_by)" +
                                 " VALUES(?,?,?,?,?,?,?)")) {
                ps.setString(1, title);   ps.setString(2, platform);
                ps.setString(3, link);    ps.setString(4, difficulty);
                ps.setString(5, ds);      ps.setString(6, algo);
                ps.setString(7, username);
                ps.executeUpdate();
                return "SUCCESS|Problem added";
            }
        }

        // ── GET PROBLEMS BY TOPIC ──────────────────────────────────────────
        private String handleGet(String topic, String type) throws SQLException {
            String col = type.equalsIgnoreCase("DS") ? "topic_ds" : "topic_algo";
            log("GET", who()+
                    " requested topic=" + topic + " type=" + type);
            StringBuilder sb = new StringBuilder("PROBLEMS");
            try (Connection c = conn();
                 PreparedStatement ps = c.prepareStatement(
                         "SELECT * FROM problems WHERE " + col + "=? ORDER BY id DESC," +
                                 "CASE LOWER(TRIM(difficulty)) WHEN 'easy' THEN 1 WHEN 'medium' THEN 2 WHEN 'hard' THEN 3 ELSE 4 END")) {
                ps.setString(1, topic);
                ResultSet rs = ps.executeQuery();
                while (rs.next()) {
                    sb.append("\n")
                            .append(rs.getInt("id")).append("|")
                            .append(safe(rs.getString("title"))).append("|")
                            .append(safe(rs.getString("platform"))).append("|")
                            .append(safe(rs.getString("link"))).append("|")
                            .append(safe(rs.getString("difficulty"))).append("|")
                            .append(safe(rs.getString("topic_ds"))).append("|")
                            .append(safe(rs.getString("topic_algo")));
                }
            }
            return sb.toString();
        }

        // ── GET ALL PROBLEMS ───────────────────────────────────────────────
        private String handleGetAll(String userId) throws SQLException {
           // log("GET_ALL", (currentUser != null ? currentUser : clientIP) +
                 //   " requested all problems");
            StringBuilder sb = new StringBuilder("PROBLEMS");
            try (Connection c = conn();
                 PreparedStatement ps = c.prepareStatement(
                         "SELECT p.*, COALESCE(up.is_marked,0) as is_marked, COALESCE(up.tries,0) as tries" +
                                 " FROM problems p LEFT JOIN user_progress up" +
                                 " ON p.id=up.problem_id AND up.user_id=? ORDER BY p.id")) {
                ps.setInt(1, Integer.parseInt(userId));
                ResultSet rs = ps.executeQuery();
                while (rs.next()) {
                    sb.append("\n")
                            .append(rs.getInt("id")).append("|")
                            .append(safe(rs.getString("title"))).append("|")
                            .append(safe(rs.getString("platform"))).append("|")
                            .append(safe(rs.getString("link"))).append("|")
                            .append(safe(rs.getString("difficulty"))).append("|")
                            .append(safe(rs.getString("topic_ds"))).append("|")
                            .append(safe(rs.getString("topic_algo"))).append("|")
                            .append(rs.getInt("is_marked")).append("|")
                            .append(rs.getInt("tries"));
                }
            }
            return sb.toString();
        }

        // ── SEARCH ────────────────────────────────────────────────────────
        private String handleSearch(String title, String platform,
                                    String difficulty, String ds,
                                    String algo) throws SQLException {
           // log("SEARCH", (currentUser != null ? currentUser : clientIP) + " searched");
            StringBuilder sql = new StringBuilder(
                    "SELECT * FROM problems WHERE 1=1 ");
            if (!title.isBlank())      sql.append("AND title LIKE ? ");
            if (!platform.isBlank())   sql.append("AND platform=? ");
            if (!difficulty.isBlank()) sql.append("AND LOWER(TRIM(difficulty))=? ");
            if (!ds.isBlank())         sql.append("AND topic_ds=? ");
            if (!algo.isBlank())       sql.append("AND topic_algo=? ");
            sql.append("ORDER BY id DESC");

            StringBuilder sb = new StringBuilder("PROBLEMS");
            try (Connection c = conn();
                 PreparedStatement ps = c.prepareStatement(sql.toString())) {
                int idx = 1;
                if (!title.isBlank())      ps.setString(idx++, "%" + title + "%");
                if (!platform.isBlank())   ps.setString(idx++, platform);
                if (!difficulty.isBlank()) ps.setString(idx++, difficulty.toLowerCase());
                if (!ds.isBlank())         ps.setString(idx++, ds);
                if (!algo.isBlank())       ps.setString(idx++, algo);
                ResultSet rs = ps.executeQuery();
                while (rs.next()) {
                    sb.append("\n")
                            .append(rs.getInt("id")).append("|")
                            .append(safe(rs.getString("title"))).append("|")
                            .append(safe(rs.getString("platform"))).append("|")
                            .append(safe(rs.getString("link"))).append("|")
                            .append(safe(rs.getString("difficulty"))).append("|")
                            .append(safe(rs.getString("topic_ds"))).append("|")
                            .append(safe(rs.getString("topic_algo")));
                }
            }
            return sb.toString();
        }

        // ── MARK PROGRESS ─────────────────────────────────────────────────
        private String handleMark(String userId, String problemId,
                                  String isMarked, String tries,
                                  String solvedDate) throws SQLException {
            log("MARK", who()+
                    " → problem #" + problemId + " = " + (isMarked.equals("1") ? "DONE" : "UNDONE"));
            try (Connection c = conn();
                 PreparedStatement ps = c.prepareStatement(
                         "INSERT INTO user_progress(user_id,problem_id,is_marked,solved_date,tries)" +
                                 " VALUES(?,?,?,?,?) ON CONFLICT(user_id,problem_id) DO UPDATE SET" +
                                 " is_marked=excluded.is_marked, solved_date=excluded.solved_date," +
                                 " tries=excluded.tries")) {
                ps.setInt(1, Integer.parseInt(userId));
                ps.setInt(2, Integer.parseInt(problemId));
                ps.setInt(3, Integer.parseInt(isMarked));
                ps.setString(4, isMarked.equals("1") ? solvedDate : null);
                ps.setInt(5, isMarked.equals("1") ? Integer.parseInt(tries) : 0);
                ps.executeUpdate();
                return "SUCCESS|Progress saved";
            }
        }

        // ── GET STATS ─────────────────────────────────────────────────────
        private String handleGetStats(String userId) throws SQLException {
           // log("STATS", (currentUser != null ? currentUser : clientIP) + " requested stats");
            try (Connection c = conn(); Statement s = c.createStatement()) {
                int total    = one(s, "SELECT COUNT(*) FROM problems");
                int solved   = one(s, "SELECT COUNT(*) FROM user_progress WHERE user_id=" + userId + " AND is_marked=1");
                int revDue   = one(s, "SELECT COUNT(*) FROM user_progress WHERE user_id=" + userId +
                        " AND is_marked=1 AND solved_date IS NOT NULL AND julianday('now')-julianday(solved_date)>=100");
                int notes    = one(s, "SELECT COUNT(*) FROM notes WHERE user_id=" + userId);
                int easy     = one(s, "SELECT COUNT(*) FROM problems WHERE LOWER(TRIM(difficulty))='easy'");
                int medium   = one(s, "SELECT COUNT(*) FROM problems WHERE LOWER(TRIM(difficulty))='medium'");
                int hard     = one(s, "SELECT COUNT(*) FROM problems WHERE LOWER(TRIM(difficulty))='hard'");
                int attempts = one(s, "SELECT COALESCE(SUM(tries),0) FROM user_progress WHERE user_id=" + userId + " AND is_marked=1 AND tries>0");
                return "STATS|" + total + "|" + solved + "|" + revDue + "|" +
                        notes + "|" + easy + "|" + medium + "|" + hard + "|" + attempts;
            }
        }

        // ── GET NOTES ─────────────────────────────────────────────────────
        private String handleGetNotes(String userId) throws SQLException {
            log("NOTES", who()+ " requested notes");
            StringBuilder sb = new StringBuilder("NOTES");
            try (Connection c = conn();
                 PreparedStatement ps = c.prepareStatement(
                         "SELECT * FROM notes WHERE user_id=? ORDER BY updated_at DESC")) {
                ps.setInt(1, Integer.parseInt(userId));
                ResultSet rs = ps.executeQuery();
                while (rs.next()) {
                    sb.append("\n")
                            .append(rs.getInt("id")).append("|")
                            .append(safe(rs.getString("title"))).append("|")
                            .append(safe(rs.getString("content"))).append("|")
                            .append(safe(rs.getString("topic"))).append("|")
                            .append(safe(rs.getString("updated_at")));
                }
            }
            return sb.toString();
        }

        // ── SAVE NOTE ─────────────────────────────────────────────────────
        private String handleSaveNote(String idStr, String userId,
                                      String title, String content,
                                      String topic) throws SQLException {
            log("NOTE_SAVE", who()+ " saved note: " + title);
            try (Connection c = conn()) {
                if (idStr.equals("-1") || idStr.isEmpty()) {
                    PreparedStatement ps = c.prepareStatement(
                            "INSERT INTO notes(user_id,title,content,topic,updated_at) VALUES(?,?,?,?,datetime('now'))");
                    ps.setInt(1, Integer.parseInt(userId));
                    ps.setString(2, title); ps.setString(3, content); ps.setString(4, topic);
                    ps.executeUpdate();
                    ResultSet rs = c.prepareStatement("SELECT last_insert_rowid()").executeQuery();
                    return "SUCCESS|" + (rs.next() ? rs.getInt(1) : -1);
                } else {
                    PreparedStatement ps = c.prepareStatement(
                            "UPDATE notes SET title=?,content=?,topic=?,updated_at=datetime('now') WHERE id=? AND user_id=?");
                    ps.setString(1, title); ps.setString(2, content); ps.setString(3, topic);
                    ps.setInt(4, Integer.parseInt(idStr)); ps.setInt(5, Integer.parseInt(userId));
                    ps.executeUpdate();
                    return "SUCCESS|" + idStr;
                }
            }
        }

        // ── DELETE NOTE ───────────────────────────────────────────────────
        private String handleDeleteNote(String noteId, String userId) throws SQLException {
            log("NOTE_DELETE", who()+ " deleted note #" + noteId);
            try (Connection c = conn();
                 PreparedStatement ps = c.prepareStatement(
                         "DELETE FROM notes WHERE id=? AND user_id=?")) {
                ps.setInt(1, Integer.parseInt(noteId));
                ps.setInt(2, Integer.parseInt(userId));
                ps.executeUpdate();
                return "SUCCESS|Note deleted";
            }
        }

        // ── GET REVISION ──────────────────────────────────────────────────
        private String handleGetRevision(String userId) throws SQLException {
            log("REVISION", who()+ " requested revision list");
            StringBuilder sb = new StringBuilder("REVISION");
            try (Connection c = conn();
                 PreparedStatement ps = c.prepareStatement(
                         "SELECT p.id,p.title,p.platform,p.difficulty,p.topic_algo,p.link," +
                                 "CAST(julianday('now')-julianday(up.solved_date) AS INTEGER) as days_ago " +
                                 "FROM user_progress up JOIN problems p ON p.id=up.problem_id " +
                                 "WHERE up.user_id=? AND up.is_marked=1 AND up.solved_date IS NOT NULL " +
                                 "AND julianday('now')-julianday(up.solved_date)>=100 ORDER BY up.solved_date ASC")) {
                ps.setInt(1, Integer.parseInt(userId));
                ResultSet rs = ps.executeQuery();
                while (rs.next()) {
                    sb.append("\n")
                            .append(rs.getInt("id")).append("|")
                            .append(safe(rs.getString("title"))).append("|")
                            .append(safe(rs.getString("platform"))).append("|")
                            .append(safe(rs.getString("difficulty"))).append("|")
                            .append(safe(rs.getString("topic_algo"))).append("|")
                            .append(safe(rs.getString("link"))).append("|")
                            .append(rs.getInt("days_ago"));
                }
            }
            return sb.toString();
        }

        // ── MARK REVISED ─────────────────────────────────────────────────
        private String handleMarkRevised(String userId, String problemId) throws SQLException {
            log("REVISED", who()+
                    " revised problem #" + problemId);
            try (Connection c = conn();
                 PreparedStatement ps = c.prepareStatement(
                         "UPDATE user_progress SET solved_date=? WHERE user_id=? AND problem_id=?")) {
                ps.setString(1, java.time.LocalDate.now().toString());
                ps.setInt(2, Integer.parseInt(userId));
                ps.setInt(3, Integer.parseInt(problemId));
                ps.executeUpdate();
                return "SUCCESS|Revision recorded";
            }
        }

        // ── Helpers ───────────────────────────────────────────────────────
        private Connection conn() throws SQLException {
            Connection c = DriverManager.getConnection(DB_URL);
            // Per-connection WAL pragma (some JDBC drivers need this explicitly)
            try (Statement s = c.createStatement()) {
                s.execute("PRAGMA journal_mode=WAL");
                s.execute("PRAGMA busy_timeout=10000");
            }
            return c;
        }

        private String who() {
            return (currentUser != null) ? currentUser : clientIP;
        }

        private int one(Statement s, String sql) throws SQLException {
            try (ResultSet rs = s.executeQuery(sql)) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }

        // Sanitize strings so | and \n don't break our pipe-delimited protocol
        private String safe(String s) {
            if (s == null) return "";
            return s.replace("|", "／").replace("\n", " ").replace("\r", "");
        }
    }
}