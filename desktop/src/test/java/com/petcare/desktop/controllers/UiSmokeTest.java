package com.petcare.desktop.controllers;

import com.petcare.desktop.PetCareApp;
import com.petcare.desktop.hibernate.CustomHibernate;
import com.petcare.desktop.hibernate.DatabaseConnection;
import com.petcare.desktop.logic.DemoData;
import com.petcare.desktop.model.User;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListView;
import javafx.scene.control.TableView;
import javafx.scene.control.TreeView;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/** Opens every tab with the demo data (H2) as administrator and as manager and selects the first rows. */
class UiSmokeTest {

    private static DatabaseConnection connection;
    private static CustomHibernate db;

    @BeforeAll
    static void start() {
        try {
            Platform.startup(() -> { });
        } catch (IllegalStateException alreadyStarted) {
            // fine
        } catch (Throwable noDisplay) {
            Assumptions.abort("JavaFX cannot start here (no display): " + noDisplay);
        }
        connection = new DatabaseConnection("PetCareTest");
        connection.connect();
        db = new CustomHibernate(connection);
        DemoData.createIfEmpty(db);
    }

    @AfterAll
    static void stop() {
        connection.disconnect();
    }

    @Test
    void administratorSeesEveryTab() throws Exception {
        User admin = LoginController.checkLogin(db, "admin", "admin");
        onFx(() -> {
            Map<String, Object> users = open("users-tab.fxml", admin);
            TableView<?> usersTable = (TableView<?>) users.get("usersTable");
            assertEquals(5, usersTable.getItems().size());
            selectRow(usersTable, 3);
            assertEquals(2, ((TableView<?>) users.get("petsTable")).getItems().size(), "owner's pets");

            Map<String, Object> companies = open("companies-tab.fxml", admin);
            selectRow((TableView<?>) companies.get("companiesTable"), 0);
            checkCommonTabs(admin);
            return null;
        });
    }

    @Test
    void managerSeesOwnCompany() throws Exception {
        User manager = LoginController.checkLogin(db, "manager", "manager");
        onFx(() -> {
            checkCommonTabs(manager);
            return null;
        });
    }

    private void checkCommonTabs(User user) throws Exception {
        Map<String, Object> services = open("services-tab.fxml", user);
        TableView<?> servicesTable = (TableView<?>) services.get("servicesTable");
        assertEquals(3, servicesTable.getItems().size());
        selectRow(servicesTable, 0);
        assertEquals(1, ((TableView<?>) services.get("historyTable")).getItems().size());
        assertEquals(1, ((ListView<?>) services.get("caretakersList")).getSelectionModel().getSelectedItems().size());

        Map<String, Object> calendar = open("calendar-tab.fxml", user);
        ComboBox<?> caretakers = (ComboBox<?>) calendar.get("caretakerCombo");
        caretakers.getSelectionModel().select(0);
        TableView<?> workDays = (TableView<?>) calendar.get("workDaysTable");
        assertEquals(5, workDays.getItems().size());
        selectRow(workDays, 0);
        assertEquals(1, ((TableView<?>) calendar.get("breaksTable")).getItems().size());

        Map<String, Object> reservations = open("reservations-tab.fxml", user);
        TableView<?> reservationsTable = (TableView<?>) reservations.get("reservationsTable");
        assertEquals(2, reservationsTable.getItems().size());
        selectRow(reservationsTable, 1);
        assertEquals(3, ((ListView<?>) reservations.get("statusHistoryList")).getItems().size());

        Map<String, Object> reviews = open("reviews-tab.fxml", user);
        assertEquals(2, ((TableView<?>) reviews.get("reviewsTable")).getItems().size());
        assertEquals(1, ((TreeView<?>) reviews.get("commentsTree")).getRoot().getChildren().size());
    }

    private void selectRow(TableView<?> table, int index) {
        table.getSelectionModel().select(index);
    }

    /** Loads a tab, calls init(user, db) and refresh(); returns the fx:id -> node map. */
    private Map<String, Object> open(String file, User user) throws Exception {
        FXMLLoader loader = new FXMLLoader(PetCareApp.class.getResource(file));
        loader.load();
        Object controller = loader.getController();
        if (controller instanceof UsersController c) { c.init(user, db); c.refresh(); }
        if (controller instanceof CompaniesController c) { c.init(user, db); c.refresh(); }
        if (controller instanceof ServicesController c) { c.init(user, db); c.refresh(); }
        if (controller instanceof CalendarController c) { c.init(user, db); c.refresh(); }
        if (controller instanceof ReservationsController c) { c.init(user, db); c.refresh(); }
        if (controller instanceof ReviewsController c) { c.init(user, db); c.refresh(); }
        return loader.getNamespace();
    }

    private static void onFx(Callable<Void> job) throws Exception {
        CompletableFuture<Void> done = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                done.complete(job.call());
            } catch (Throwable e) {
                done.completeExceptionally(e);
            }
        });
        done.get(60, TimeUnit.SECONDS);
    }
}
