package com.petcare.desktop;

import com.petcare.desktop.hibernate.CustomHibernate;
import com.petcare.desktop.hibernate.DatabaseConnection;
import com.petcare.desktop.logic.DemoData;
import com.petcare.desktop.utils.Alerts;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class PetCareApp extends Application {

    /** One connection for the whole app; Data > Connect / Disconnect opens and closes it. */
    public static final DatabaseConnection connection = new DatabaseConnection("PetCare");
    public static boolean demoDataCreated;

    @Override
    public void start(Stage stage) throws IOException {
        try {
            connection.connect();
            demoDataCreated = DemoData.createIfEmpty(new CustomHibernate(connection));
        } catch (RuntimeException e) {
            connection.disconnect();
            Alerts.error("Cannot connect to MySQL at localhost:3306: " + e.getMessage());
            Platform.exit();
            return;
        }
        showLogin(stage);
    }

    @Override
    public void stop() {
        connection.disconnect();
    }

    public static void showLogin(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(PetCareApp.class.getResource("login.fxml"));
        stage.setTitle("PetCare - Login");
        stage.setScene(styledScene(loader.load()));
        stage.centerOnScreen();
        stage.show();
    }

    public static Scene styledScene(Parent root) {
        Scene scene = new Scene(root);
        scene.getStylesheets().add(PetCareApp.class.getResource("style.css").toExternalForm());
        return scene;
    }
}
