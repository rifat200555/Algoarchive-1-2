package com.example;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class Main extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        // Show server setup screen FIRST
        FXMLLoader loader = new FXMLLoader(Main.class.getResource("ServerSetup.fxml"));
        Scene scene = new Scene(loader.load());
        stage.setTitle("ALGOARCHIVE");
        stage.setScene(scene);
        stage.setMaximized(true);
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}