module com.example {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires java.desktop;
    requires java.net.http;
    requires jdk.httpserver;

    opens com.example to javafx.fxml;
    exports com.example;
}