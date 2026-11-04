package coursework.courseworkprif.fxcontrollers;

import coursework.courseworkprif.HelloApplication;
import coursework.courseworkprif.hibernate.CustomHibernate;
import coursework.courseworkprif.hibernate.DataAccessException;
import coursework.courseworkprif.model.Administrator;
import coursework.courseworkprif.model.CompanyManager;
import coursework.courseworkprif.model.User;
import coursework.courseworkprif.ui.Ui;
import coursework.courseworkprif.utils.PasswordUtils;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;

public class LoginForm {

    public PasswordField passwordField;
    public TextField usernameField;
    public Label errorLabel;
    public Label noteLabel;

    public void initialize() {
        noteLabel.setVisible(HelloApplication.firstRun);
        noteLabel.setManaged(HelloApplication.firstRun);
    }

    public void validateAndLogin() throws IOException {
        User user;
        try {
            if (!HelloApplication.connection.isConnected()) {
                HelloApplication.connection.connect();
            }
            user = authenticate(HelloApplication.connection.db(), usernameField.getText(), passwordField.getText());
        } catch (IllegalStateException | DataAccessException e) {
            errorLabel.setText(e.getMessage());
            passwordField.clear();
            return;
        }
        openMain((Stage) passwordField.getScene().getWindow(), user);
    }

    /** Returns the user when the credentials are valid and the user may use the desktop application. */
    public static User authenticate(CustomHibernate db, String username, String password) {
        if (username == null || username.isBlank()) {
            throw new IllegalStateException("Enter a username.");
        }
        User user = db.findUserByUsername(username.trim())
                .orElseThrow(() -> new IllegalStateException("Unknown user: " + username.trim()));
        if (!PasswordUtils.verify(password == null ? "" : password, user.getPasswordHash())) {
            throw new IllegalStateException("Wrong password.");
        }
        if (user.isBlocked()) {
            throw new IllegalStateException("This user is blocked.");
        }
        if (!(user instanceof Administrator || user instanceof CompanyManager)) {
            throw new IllegalStateException(
                    "Only administrators and company managers can use the desktop application.");
        }
        return user;
    }

    private void openMain(Stage stage, User user) throws IOException {
        FXMLLoader loader = new FXMLLoader(HelloApplication.class.getResource("main-form.fxml"));
        Parent root = loader.load();
        MainForm main = loader.getController();
        main.start(user, HelloApplication.connection, stage);
        stage.setTitle(user instanceof Administrator ? "PetCare - Administration" : "PetCare - Company management");
        stage.setScene(Ui.styled(new Scene(root, 1200, 750)));
        stage.centerOnScreen();
    }
}
