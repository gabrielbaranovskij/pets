package com.petcare.desktop.controllers;

import com.petcare.desktop.PetCareApp;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/** Loads every FXML file, so a wrong fx:id, onAction or fx:controller name fails the build. */
class FxmlTest {

    @BeforeAll
    static void startJavaFx() {
        try {
            Platform.startup(() -> { });
        } catch (IllegalStateException alreadyStarted) {
            // fine
        } catch (Throwable noDisplay) {
            Assumptions.abort("JavaFX cannot start here (no display): " + noDisplay);
        }
    }

    @Test
    void everyFxmlLoadsWithItsController() throws Exception {
        String[] files = {"login.fxml", "main.fxml", "users-tab.fxml", "user-form.fxml", "companies-tab.fxml",
                "services-tab.fxml", "calendar-tab.fxml", "reservations-tab.fxml", "chat.fxml", "report.fxml",
                "reviews-tab.fxml"};
        for (String file : files) {
            CompletableFuture<Object> controller = new CompletableFuture<>();
            Platform.runLater(() -> {
                try {
                    FXMLLoader loader = new FXMLLoader(PetCareApp.class.getResource(file));
                    loader.load();
                    controller.complete(loader.getController());
                } catch (Throwable e) {
                    controller.completeExceptionally(e);
                }
            });
            assertNotNull(controller.get(30, TimeUnit.SECONDS), file);
        }
    }
}
