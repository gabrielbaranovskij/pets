package com.petcare.desktop.controllers;

import com.petcare.desktop.PetCareApp;
import com.petcare.desktop.hibernate.CustomHibernate;
import com.petcare.desktop.hibernate.DatabaseConnection;
import com.petcare.desktop.model.Administrator;
import com.petcare.desktop.model.User;
import com.petcare.desktop.utils.Alerts;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Main window: menu, one tab per area, status bar.
 * Each tab has its own FXML (fx:include) and controller, JavaFX puts it into the "...Controller" fields.
 */
public class MainController {

    @FXML
    private TabPane tabPane;
    @FXML
    private Tab usersTab;
    @FXML
    private Tab companiesTab;
    @FXML
    private Tab servicesTab;
    @FXML
    private Tab calendarTab;
    @FXML
    private Tab reservationsTab;
    @FXML
    private Tab reviewsTab;
    @FXML
    private UsersController usersController;
    @FXML
    private CompaniesController companiesController;
    @FXML
    private ServicesController servicesController;
    @FXML
    private CalendarController calendarController;
    @FXML
    private ReservationsController reservationsController;
    @FXML
    private ReviewsController reviewsController;
    @FXML
    private Label userStatus;
    @FXML
    private Label dbStatus;
    @FXML
    private MenuItem connectItem;
    @FXML
    private MenuItem disconnectItem;

    private final DatabaseConnection connection = PetCareApp.connection;

    public void start(User user) {
        CustomHibernate db = new CustomHibernate(connection);
        if (!(user instanceof Administrator)) {
            tabPane.getTabs().removeAll(usersTab, companiesTab);
        }
        usersController.init(user, db);
        companiesController.init(user, db);
        servicesController.init(user, db);
        calendarController.init(user, db);
        reservationsController.init(user, db);
        reviewsController.init(user, db);

        userStatus.setText("Logged in: " + user.getUsername() + " (" + user.getClass().getSimpleName() + ")");
        tabPane.getSelectionModel().selectedItemProperty().addListener((observable, oldTab, newTab) -> refreshTab(newTab));
        showConnectionState();
        refreshTab(tabPane.getSelectionModel().getSelectedItem());
    }

    /** Reloads the data of one tab from the database. */
    private void refreshTab(Tab tab) {
        if (!connection.isConnected()) {
            return;
        }
        try {
            if (tab == usersTab) {
                usersController.refresh();
            } else if (tab == companiesTab) {
                companiesController.refresh();
            } else if (tab == servicesTab) {
                servicesController.refresh();
            } else if (tab == calendarTab) {
                calendarController.refresh();
            } else if (tab == reservationsTab) {
                reservationsController.refresh();
            } else if (tab == reviewsTab) {
                reviewsController.refresh();
            }
        } catch (RuntimeException e) {
            Alerts.error("Cannot load data: " + e.getMessage());
        }
    }

    @FXML
    private void refreshAll() {
        for (Tab tab : tabPane.getTabs()) {
            refreshTab(tab);
        }
    }

    @FXML
    private void connect() {
        try {
            connection.connect();
        } catch (RuntimeException e) {
            Alerts.error("Cannot connect to the database: " + e.getMessage());
        }
        showConnectionState();
        refreshAll();
    }

    @FXML
    private void disconnect() {
        connection.disconnect();
        showConnectionState();
    }

    @FXML
    private void logout() throws IOException {
        PetCareApp.showLogin((Stage) tabPane.getScene().getWindow());
    }

    @FXML
    private void exit() {
        Platform.exit();
    }

    @FXML
    private void about() {
        Alerts.info("PetCare desktop app for administrators and company managers.");
    }

    private void showConnectionState() {
        boolean connected = connection.isConnected();
        dbStatus.setText(connected ? "Database: connected (" + connection.getUrl() + ")" : "Database: disconnected");
        connectItem.setDisable(connected);
        disconnectItem.setDisable(!connected);
        tabPane.setDisable(!connected);
    }
}
