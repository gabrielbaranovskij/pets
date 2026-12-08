package com.petcare.desktop.controllers;

import com.petcare.desktop.PetCareApp;
import com.petcare.desktop.hibernate.CustomHibernate;
import com.petcare.desktop.model.Administrator;
import com.petcare.desktop.model.CompanyManager;
import com.petcare.desktop.model.User;
import com.petcare.desktop.utils.PasswordUtils;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;

public class LoginController {

    @FXML
    private TextField usernameField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private Label errorLabel;
    @FXML
    private Label noteLabel;

    @FXML
    private void initialize() {
        noteLabel.setVisible(PetCareApp.demoDataCreated);
        noteLabel.setManaged(PetCareApp.demoDataCreated);
    }

    @FXML
    private void login() throws IOException {
        User user;
        try {
            if (!PetCareApp.connection.isConnected()) {
                PetCareApp.connection.connect();
            }
            user = checkLogin(new CustomHibernate(PetCareApp.connection), usernameField.getText(),
                    passwordField.getText());
        } catch (RuntimeException e) {
            errorLabel.setText(e.getMessage());
            passwordField.clear();
            return;
        }
        openMainWindow(user);
    }

    /** Requirements 2-4: password hash check, blocked users and only admins/managers in the desktop app. */
    public static User checkLogin(CustomHibernate db, String username, String password) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Enter a username.");
        }
        User user = db.findUserByUsername(username.trim());
        if (user == null || !PasswordUtils.verify(password == null ? "" : password, user.getPasswordHash())) {
            throw new IllegalArgumentException("Wrong username or password.");
        }
        if (user.isBlocked()) {
            throw new IllegalArgumentException("This user is blocked and cannot log in.");
        }
        if (!(user instanceof Administrator) && !(user instanceof CompanyManager)) {
            throw new IllegalArgumentException(
                    "Only administrators and company managers can use the desktop app. Use the Android app.");
        }
        return user;
    }

    private void openMainWindow(User user) throws IOException {
        FXMLLoader loader = new FXMLLoader(PetCareApp.class.getResource("main.fxml"));
        Parent root = loader.load();
        MainController mainController = loader.getController();
        mainController.start(user);
        Stage stage = (Stage) usernameField.getScene().getWindow();
        stage.setTitle(user instanceof Administrator ? "PetCare - Administrator" : "PetCare - Company manager");
        stage.setScene(PetCareApp.styledScene(root));
        stage.setWidth(1250);
        stage.setHeight(800);
        stage.centerOnScreen();
    }
}
