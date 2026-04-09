package com.example;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

/**
 * Central scene-switching utility.
 * Uses the context class loader so resource lookup works correctly
 * for ALL client instances (Client 1, Client 2, etc.) regardless
 * of how the jar was launched.
 */
public class SceneUtil {

    public static void switchTo(Stage stage, String fxmlName) {
        try {
            URL url = SceneUtil.class.getResource(fxmlName);
            if (url == null) {
                // fallback — works for every JVM instance
                url = Thread.currentThread()
                        .getContextClassLoader()
                        .getResource("com/example/" + fxmlName);
            }
            if (url == null) {
                System.err.println("[SceneUtil] Cannot find FXML: " + fxmlName);
                return;
            }
            Parent root = FXMLLoader.load(url);
            double w = stage.getWidth();
            double h = stage.getHeight();
            stage.setScene(new Scene(root, w, h));
            stage.show();
        } catch (IOException e) {
            System.err.println("[SceneUtil] Failed to load: " + fxmlName);
            e.printStackTrace();
        }
    }
}