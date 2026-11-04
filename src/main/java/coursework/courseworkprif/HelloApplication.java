package coursework.courseworkprif;

import coursework.courseworkprif.hibernate.CustomHibernate;
import coursework.courseworkprif.model.Administrator;
import coursework.courseworkprif.model.User;
import coursework.courseworkprif.ui.Ui;
import coursework.courseworkprif.utils.PasswordUtils;
import coursework.courseworkprif.hibernate.DatabaseConnection;
import jakarta.persistence.Persistence;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class HelloApplication extends Application {
    public static DatabaseConnection connection =
            new DatabaseConnection(() -> Persistence.createEntityManagerFactory("PetCare"));
    public static boolean firstRun;

    @Override
    public void start(Stage stage) throws IOException {
        try {
            connection.connect();
            seedAdminIfEmpty(connection.db());
        } catch (RuntimeException e) {
            connection.disconnect();
            Ui.error(null, "Cannot connect to MySQL at localhost:3306: " + e.getMessage());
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
        FXMLLoader loader = new FXMLLoader(HelloApplication.class.getResource("login-form.fxml"));
        Scene scene = Ui.styled(new Scene(loader.load()));
        stage.setTitle("PetCare - Login");
        stage.setScene(scene);
        stage.sizeToScene();
        stage.centerOnScreen();
        stage.show();
    }

    public static void seedAdminIfEmpty(CustomHibernate db) {
        if (!db.findAll(User.class).isEmpty()) {
            return;
        }
        Administrator admin = new Administrator();
        admin.setUsername("admin");
        admin.setPasswordHash(PasswordUtils.hash("admin"));
        admin.setName("Administrator");
        db.create(admin);
        firstRun = true;
    }
}
