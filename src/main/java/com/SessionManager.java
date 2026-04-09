package com.example;

/**
 * Simple singleton to hold the currently logged-in user across scenes.
 * Since all problems are shared/visible to all users, this is mainly
 * used for displaying the username and for revision tracking.
 */
public class SessionManager {

    private static int    currentUserId   = -1;
    private static String currentUsername = "Guest";

    public static void setCurrentUser(int id, String username) {
        currentUserId   = id;
        currentUsername = username;
    }

    public static int    getCurrentUserId()   { return currentUserId;   }
    public static String getCurrentUsername() { return currentUsername; }

    public static boolean isLoggedIn() { return currentUserId != -1; }
}