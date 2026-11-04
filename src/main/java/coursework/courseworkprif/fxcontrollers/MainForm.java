package coursework.courseworkprif.fxcontrollers;

import coursework.courseworkprif.HelloApplication;
import coursework.courseworkprif.hibernate.DatabaseConnection;
import coursework.courseworkprif.model.User;
import coursework.courseworkprif.ui.EntityTabs;
import coursework.courseworkprif.ui.Ui;
import javafx.application.Platform;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.io.IOException;

public class MainForm {

    public StackPane content;
    public Label userStatus;
    public Label dbStatus;
    public MenuItem connectItem;
    public MenuItem disconnectItem;

    private EntityTabs.Built tabs;
    private DatabaseConnection connection;
    private Stage stage;

    public void start(User user, DatabaseConnection connection, Stage stage) {
        this.stage = stage;
        this.connection = connection;
        tabs = EntityTabs.build(connection.db(), user);
        content.getChildren().setAll(tabs.pane());
        userStatus.setText("Logged in: " + user.getUsername() + " (" + user.getClass().getSimpleName() + ")");
        showConnectionState();
        if (connection.isConnected()) {
            tabs.refreshAll();
        }
    }

    public void logout() throws IOException {
        HelloApplication.showLogin(stage);
    }

    public void exit() {
        Platform.exit();
    }

    public void refreshAll() {
        tabs.refreshAll();
    }

    public void connect() {
        try {
            connection.connect();
        } catch (IllegalStateException e) {
            Ui.error(stage, "Cannot connect to the database: " + e.getMessage());
            showConnectionState();
            return;
        }
        showConnectionState();
        tabs.refreshAll();
    }

    public void disconnect() {
        connection.disconnect();
        tabs.clearAll();
        showConnectionState();
    }

    public void about() {
        Ui.info(stage, "PetCare desktop administration\nManage users, companies, pets, services, schedules, "
                + "reservations, reports and feedback.");
    }

    private void showConnectionState() {
        boolean connected = connection.isConnected();
        dbStatus.setText(connected ? "Database: connected (" + connection.url() + ")" : "Database: disconnected");
        connectItem.setDisable(connected);
        disconnectItem.setDisable(!connected);
        content.setDisable(!connected);
    }
}
